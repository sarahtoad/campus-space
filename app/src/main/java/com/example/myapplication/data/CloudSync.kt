package com.example.myapplication.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source

/**
 * Online side of the app: sign-in with Firebase Authentication, and the online copy of the
 * reservations, messages and account requests in Cloud Firestore.
 *
 * Nothing can be read or written online without being signed in: the security rules
 * (`firestore.rules`) check who the user is and what their role allows. Passwords are kept
 * by Firebase Authentication and are never written to the database.
 *
 * Every signed-in phone listens to the same collections, so a change made on one phone
 * reaches the others within a second or two. Rooms are not synchronised; they stay in the
 * local SQLite file.
 */
internal class CloudSync private constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val loginDomain: String
) {

    // Listeners of the open session. They are removed at sign-out.
    private val listeners = mutableListOf<ListenerRegistration>()

    // ---- Session ----

    /**
     * Signs in with Firebase Authentication, then loads the profile that gives the role.
     * The session stays open until [endSession]. A network failure is retried once.
     */
    fun signIn(username: String, password: String, retriesLeft: Int = 1, onResult: (CloudSignIn) -> Unit) {
        auth.signInWithEmailAndPassword(loginEmail(username), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onResult(CloudSignIn.Unavailable)
                } else {
                    loadProfile(uid, onResult)
                }
            }
            .addOnFailureListener { error ->
                when (error) {
                    is FirebaseAuthInvalidCredentialsException,
                    is FirebaseAuthInvalidUserException -> onResult(CloudSignIn.WrongCredentials)
                    is FirebaseTooManyRequestsException -> onResult(CloudSignIn.TooManyAttempts)
                    else -> {
                        // No network, or a connection that did not open in time.
                        Log.w(TAG, "Sign-in did not reach the server", error)
                        if (retriesLeft > 0) {
                            signIn(username, password, retriesLeft - 1, onResult)
                        } else {
                            onResult(CloudSignIn.Unavailable)
                        }
                    }
                }
            }
    }

    /** Accounts created by the organisation (admin, clubs, teachers) have a `users` document. */
    private fun loadProfile(uid: String, onResult: (CloudSignIn) -> Unit) {
        fetchFromServer(firestore.collection(USERS).document(uid), onResult) { profile ->
            if (profile.exists()) {
                onResult(CloudSignIn.Member(profile.toUserAccount()))
            } else {
                loadAccountRequest(uid, onResult)
            }
        }
    }

    /** A teacher who asked for an account is a member once the administrator approved the request. */
    private fun loadAccountRequest(uid: String, onResult: (CloudSignIn) -> Unit) {
        fetchFromServer(firestore.collection(ACCOUNT_REQUESTS).document(uid), onResult) { document ->
            if (!document.exists()) {
                // The password was registered but the request never reached the database.
                auth.signOut()
                onResult(CloudSignIn.RequestIncomplete)
                return@fetchFromServer
            }
            val request = document.toAccountRequest()
            when (request.status) {
                ReservationStatus.APPROVED -> onResult(
                    CloudSignIn.Member(
                        UserAccount(
                            username = request.username,
                            passwordHash = "",
                            fullName = request.fullName,
                            role = UserRole.TEACHER,
                            department = "Faculty",
                            email = request.email,
                            title = "Teacher"
                        )
                    )
                )
                ReservationStatus.PENDING -> {
                    auth.signOut()
                    onResult(CloudSignIn.RequestPending)
                }
                ReservationStatus.REJECTED -> {
                    auth.signOut()
                    onResult(CloudSignIn.RequestRejected)
                }
            }
        }
    }

    /**
     * Reads a document from the server, never from the offline cache: the role and the
     * approval must be the current ones. A slow first connection is retried once.
     */
    private fun fetchFromServer(
        document: DocumentReference,
        onResult: (CloudSignIn) -> Unit,
        retriesLeft: Int = 1,
        onFound: (DocumentSnapshot) -> Unit
    ) {
        document.get(Source.SERVER)
            .addOnSuccessListener { onFound(it) }
            .addOnFailureListener { error ->
                val serverNotReached = (error as? FirebaseFirestoreException)?.code ==
                    FirebaseFirestoreException.Code.UNAVAILABLE
                if (serverNotReached && retriesLeft > 0) {
                    fetchFromServer(document, onResult, retriesLeft - 1, onFound)
                } else {
                    failSignIn(error, onResult)
                }
            }
    }

    private fun failSignIn(error: Exception, onResult: (CloudSignIn) -> Unit) {
        Log.w(TAG, "The profile could not be loaded", error)
        auth.signOut()
        onResult(CloudSignIn.Unavailable)
    }

    /** Stops listening and closes the Firebase session. */
    fun endSession() {
        listeners.forEach { it.remove() }
        listeners.clear()
        auth.signOut()
    }

    // ---- Reservations and messages ----

    /**
     * Calls [onChange] with the full list each time it changes.
     * `fromServer` is false while the list only comes from the offline cache.
     */
    fun listenToReservations(onChange: (items: List<Reservation>, fromServer: Boolean) -> Unit) {
        listen(firestore.collection(RESERVATIONS), { it.toReservation() }, onChange)
    }

    fun listenToMessages(onChange: (items: List<ChatMessage>, fromServer: Boolean) -> Unit) {
        listen(firestore.collection(MESSAGES), { it.toChatMessage() }, onChange)
    }

    /** Creates the reservation document (a booking request, or a row uploaded by the administrator). */
    fun saveReservation(reservation: Reservation) {
        firestore.collection(RESERVATIONS)
            .document(reservation.reservationId)
            .set(reservation.toCloudMap())
            .addOnFailureListener { Log.w(TAG, "Reservation ${reservation.reservationId} was not saved online", it) }
    }

    /** Creates the message document. */
    fun saveMessage(message: ChatMessage) {
        firestore.collection(MESSAGES)
            .document(message.messageId)
            .set(message.toCloudMap())
            .addOnFailureListener { Log.w(TAG, "Message ${message.messageId} was not saved online", it) }
    }

    // ---- Teacher account requests ----

    /** Only the administrator is allowed to read the whole list. */
    fun listenToAccountRequests(onChange: (List<AccountRequest>) -> Unit) {
        listen(firestore.collection(ACCOUNT_REQUESTS), { it.toAccountRequest() }) { items, _ -> onChange(items) }
    }

    /**
     * Registers the identifier and password with Firebase Authentication, then stores the
     * request as PENDING. Calls [onResult] with null on success, or with a message to show.
     */
    fun submitAccountRequest(
        username: String,
        fullName: String,
        email: String,
        password: String,
        onResult: (String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(loginEmail(username), password)
            .addOnSuccessListener { result ->
                storeAccountRequest(result.user?.uid, username, fullName, email, onResult)
            }
            .addOnFailureListener { error ->
                when (error) {
                    // The identifier is registered already: finish an interrupted attempt if it is this person's.
                    is FirebaseAuthUserCollisionException -> resumeAccountRequest(username, fullName, email, password, onResult)
                    is FirebaseAuthWeakPasswordException -> onResult("Choose a stronger password of at least 6 characters.")
                    is FirebaseAuthInvalidCredentialsException -> onResult(IDENTIFIER_NOT_VALID)
                    is FirebaseNetworkException -> onResult(NO_CONNECTION)
                    else -> {
                        Log.w(TAG, "Account request failed", error)
                        onResult(REQUEST_NOT_SENT)
                    }
                }
            }
    }

    private fun resumeAccountRequest(
        username: String,
        fullName: String,
        email: String,
        password: String,
        onResult: (String?) -> Unit
    ) {
        auth.signInWithEmailAndPassword(loginEmail(username), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid == null) {
                    onResult(IDENTIFIER_TAKEN)
                    return@addOnSuccessListener
                }
                firestore.collection(ACCOUNT_REQUESTS).document(uid).get()
                    .addOnSuccessListener { existing ->
                        if (existing.exists()) {
                            auth.signOut()
                            onResult(REQUEST_EXISTS)
                        } else {
                            storeAccountRequest(uid, username, fullName, email, onResult)
                        }
                    }
                    .addOnFailureListener {
                        auth.signOut()
                        onResult(REQUEST_NOT_SENT)
                    }
            }
            .addOnFailureListener { error ->
                onResult(if (error is FirebaseNetworkException) NO_CONNECTION else IDENTIFIER_TAKEN)
            }
    }

    private fun storeAccountRequest(
        uid: String?,
        username: String,
        fullName: String,
        email: String,
        onResult: (String?) -> Unit
    ) {
        if (uid == null) {
            onResult(REQUEST_NOT_SENT)
            return
        }
        val request = mapOf(
            "username" to username,
            "usernameLower" to username.lowercase(),
            "fullName" to fullName,
            "email" to email,
            "status" to ReservationStatus.PENDING.name,
            "createdAt" to System.currentTimeMillis()
        )
        firestore.collection(ACCOUNT_REQUESTS).document(uid).set(request)
            .addOnSuccessListener {
                auth.signOut()
                onResult(null)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Account request was not stored", error)
                auth.signOut()
                onResult(REQUEST_NOT_SENT)
            }
    }

    fun setAccountRequestStatus(requestId: String, status: ReservationStatus) {
        firestore.collection(ACCOUNT_REQUESTS)
            .document(requestId)
            .update("status", status.name)
            .addOnFailureListener { Log.w(TAG, "Account request $requestId was not updated", it) }
    }

    // ---- Helpers ----

    /** Firebase Authentication signs in with an email: the identifier is turned into one. */
    private fun loginEmail(username: String) = "${loginNameOf(username)}@$loginDomain"

    private fun DocumentSnapshot.toUserAccount() = UserAccount(
        username = getString("username").orEmpty(),
        passwordHash = "",
        fullName = getString("fullName").orEmpty(),
        role = parseEnum(getString("role"), UserRole.TEACHER),
        department = getString("department") ?: "General",
        email = getString("email").orEmpty(),
        title = getString("title").orEmpty()
    )

    private fun DocumentSnapshot.toAccountRequest() = AccountRequest(
        requestId = id,
        username = getString("username").orEmpty(),
        fullName = getString("fullName").orEmpty(),
        email = getString("email").orEmpty(),
        status = parseEnum(getString("status"), ReservationStatus.PENDING),
        createdAt = getLong("createdAt") ?: 0L
    )

    private fun <T> listen(
        collection: CollectionReference,
        parse: (DocumentSnapshot) -> T,
        onChange: (items: List<T>, fromServer: Boolean) -> Unit
    ) {
        // MetadataChanges.INCLUDE also reports "cache -> server" transitions, which the
        // first synchronisation needs even when the data itself did not change.
        listeners += collection.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null || snapshot == null) {
                Log.w(TAG, "Listening to ${collection.path} stopped; the app continues with local data", error)
                return@addSnapshotListener
            }
            onChange(snapshot.documents.map(parse), !snapshot.metadata.isFromCache)
        }
    }

    private fun Reservation.toCloudMap(): Map<String, Any> = mapOf(
        "roomId" to roomId,
        "roomName" to roomName,
        "userId" to userId,
        "userName" to userName,
        "userRole" to userRole.name,
        "date" to date,
        "timeSlot" to timeSlot,
        "status" to status.name,
        "purpose" to purpose,
        "createdAt" to createdAt
    )

    private fun DocumentSnapshot.toReservation() = Reservation(
        reservationId = id,
        roomId = getString("roomId").orEmpty(),
        roomName = getString("roomName").orEmpty(),
        userId = getString("userId").orEmpty(),
        userName = getString("userName").orEmpty(),
        userRole = parseEnum(getString("userRole"), UserRole.TEACHER),
        date = getString("date").orEmpty(),
        timeSlot = getString("timeSlot").orEmpty(),
        status = parseEnum(getString("status"), ReservationStatus.PENDING),
        purpose = getString("purpose").orEmpty(),
        createdAt = getLong("createdAt") ?: 0L
    )

    private fun ChatMessage.toCloudMap(): Map<String, Any> = mapOf(
        "senderId" to senderId,
        "senderName" to senderName,
        "text" to text,
        "timestamp" to timestamp,
        "senderRole" to senderRole.name
    )

    private fun DocumentSnapshot.toChatMessage() = ChatMessage(
        messageId = id,
        senderId = getString("senderId").orEmpty(),
        senderName = getString("senderName").orEmpty(),
        text = getString("text").orEmpty(),
        timestamp = getLong("timestamp") ?: 0L,
        senderRole = parseEnum(getString("senderRole"), UserRole.TEACHER)
    )

    private inline fun <reified T : Enum<T>> parseEnum(value: String?, fallback: T): T {
        return runCatching { enumValueOf<T>(value.orEmpty()) }.getOrDefault(fallback)
    }

    companion object {
        private const val TAG = "CloudSync"
        private const val USERS = "users"
        private const val RESERVATIONS = "reservations"
        private const val MESSAGES = "messages"
        private const val ACCOUNT_REQUESTS = "accountRequests"

        private const val NO_CONNECTION = "No connection. Check your internet access and try again."
        private const val REQUEST_NOT_SENT = "The request could not be sent. Try again in a moment."
        private const val IDENTIFIER_TAKEN = "This identifier is already used. Choose another one."
        private const val IDENTIFIER_NOT_VALID = "This identifier is not valid. Use letters and digits only."
        private const val REQUEST_EXISTS = "An account request already exists for this identifier."

        /**
         * Returns null when the app was built without `app/google-services.json`:
         * Firebase is then not configured and the app works with local data only.
         */
        fun createOrNull(context: Context): CloudSync? {
            if (FirebaseApp.getApps(context).isEmpty()) {
                Log.i(TAG, "Firebase is not configured; cloud sync is off")
                return null
            }
            return runCatching {
                val projectId = FirebaseApp.getInstance().options.projectId ?: "campusspace"
                CloudSync(FirebaseFirestore.getInstance(), FirebaseAuth.getInstance(), "$projectId.firebaseapp.com")
            }
                .onFailure { Log.w(TAG, "Cloud sync could not start", it) }
                .getOrNull()
        }
    }
}

/**
 * The part before the `@` of the sign-in address built from an identifier:
 * lower case, spaces replaced by dots ("Open Source" becomes "open.source").
 */
internal fun loginNameOf(username: String): String {
    return username.trim().lowercase().replace(Regex("\\s+"), ".")
}

/** Answer of an online sign-in. */
internal sealed class CloudSignIn {
    /** Signed in, and allowed to use the app with this profile. */
    data class Member(val account: UserAccount) : CloudSignIn()
    object WrongCredentials : CloudSignIn()
    object RequestPending : CloudSignIn()
    object RequestRejected : CloudSignIn()
    object RequestIncomplete : CloudSignIn()
    object TooManyAttempts : CloudSignIn()
    object Unavailable : CloudSignIn()
}
