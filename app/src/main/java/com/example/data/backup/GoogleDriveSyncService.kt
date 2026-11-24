package com.example.data.backup

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.R
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DriveFileListResponse(
    val files: List<DriveSnapshotInfo> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DriveSnapshotInfo(
    val id: String,
    val name: String,
    val size: String? = null,
    val modifiedTime: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveUploadResponse(
    val id: String,
    val name: String
)

interface GoogleDriveRestApi {
    @GET("drive/v3/files")
    suspend fun listBackups(
        @Header("Authorization") bearerToken: String,
        @Query("q") query: String = "trashed = false and name contains 'EagleMira_NotiVault'",
        @Query("spaces") spaces: String = "drive",
        @Query("fields") fields: String = "files(id,name,size,modifiedTime)",
        @Query("orderBy") orderBy: String = "modifiedTime desc"
    ): DriveFileListResponse

    @Multipart
    @POST("upload/drive/v3/files?uploadType=multipart")
    suspend fun uploadSnapshot(
        @Header("Authorization") bearerToken: String,
        @Part("metadata") metadata: RequestBody,
        @Part file: MultipartBody.Part
    ): DriveUploadResponse

    @GET("drive/v3/files/{fileId}?alt=media")
    suspend fun downloadFile(
        @Header("Authorization") bearerToken: String,
        @Path("fileId") fileId: String
    ): ResponseBody
}

data class GoogleUserProfile(
    val email: String,
    val displayName: String?
)

class GoogleDriveSyncService(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val api: GoogleDriveRestApi = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoogleDriveRestApi::class.java)

    fun buildDriveAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope("https://www.googleapis.com/auth/drive.appdata"),
                    Scope("https://www.googleapis.com/auth/drive.file")
                )
            )
            .build()
    }

    suspend fun signInWithGoogle(activity: Activity): Result<GoogleUserProfile> = runCatching {
        val webClientId = context.getString(R.string.default_web_client_id)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val credentialManager = CredentialManager.create(activity)
        val result = credentialManager.getCredential(activity, request)
        val googleIdCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
        GoogleUserProfile(
            email = googleIdCredential.id,
            displayName = googleIdCredential.displayName
        )
    }

    suspend fun signOut() {
        runCatching {
            CredentialManager.create(context)
                .clearCredentialState(ClearCredentialStateRequest())
        }
    }

    suspend fun listCloudSnapshots(accessToken: String): Result<List<DriveSnapshotInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                api.listBackups(bearerToken = "Bearer $accessToken").files
            }
        }

    suspend fun uploadSnapshotToDrive(
        accessToken: String,
        fileName: String,
        bytes: ByteArray,
        isEncrypted: Boolean
    ): Result<DriveUploadResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = if (isEncrypted) "application/octet-stream" else "application/json"
            val escapedName = fileName.replace("\"", "")
            val metadataJson = """{"name":"$escapedName","mimeType":"$mimeType"}"""
            val metadataBody = metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            val fileBody = bytes.toRequestBody(mimeType.toMediaType())
            val filePart = MultipartBody.Part.createFormData("file", escapedName, fileBody)
            api.uploadSnapshot(
                bearerToken = "Bearer $accessToken",
                metadata = metadataBody,
                file = filePart
            )
        }
    }

    suspend fun downloadSnapshotBytes(
        accessToken: String,
        fileId: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            api.downloadFile(
                bearerToken = "Bearer $accessToken",
                fileId = fileId
            ).use { it.bytes() }
        }
    }

    @Suppress("DEPRECATION")
    fun getSigningCertificateSha1(): String? {
        return runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners
            } else {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                ).signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }
}
