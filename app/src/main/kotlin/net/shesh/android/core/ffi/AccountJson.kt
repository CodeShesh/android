package net.shesh.android.core.ffi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import net.shesh.android.core.CoreException
import net.shesh.android.core.Phone
import net.shesh.android.core.PhoneSelection

@Serializable
internal data class AccountJson(
    val email: String = "",
    @SerialName("organization_name") val organization: String? = null,
    @SerialName("plan_max_credentials") val maxCodes: Int? = null,
    @SerialName("plan_max_phones") val maxPhones: Int? = null,
)

@Serializable
internal data class PhoneJson(
    val id: String,
    @SerialName("phone_e164") val number: String,
    @SerialName("is_primary") val isPrimary: Boolean = false,
    @SerialName("has_pin") val hasPin: Boolean = false,
    @SerialName("is_verified") val isVerified: Boolean? = false,
    @SerialName("is_disabled") val isDisabled: Boolean = false,
    @SerialName("totp_credential_ids") val credentialIds: String? = null,
)

@Serializable
internal data class PinJson(val pin: String)

internal object AccountJsonFormat {
    private val json = Json { ignoreUnknownKeys = true }

    fun account(text: String): AccountJson = decode { json.decodeFromString(AccountJson.serializer(), text) }

    fun phones(text: String): List<PhoneJson> = decode { json.decodeFromString(ListSerializer(PhoneJson.serializer()), text) }

    fun pin(text: String): String = decode { json.decodeFromString(PinJson.serializer(), text).pin }

    private inline fun <T> decode(block: () -> T): T = try {
        block()
    } catch (_: IllegalArgumentException) {
        throw CoreException(BAD_ANSWER)
    }

    const val BAD_ANSWER = "bad_server_answer"
}

internal class PhoneView(val phone: Phone, val unseenServerIds: List<String>)

internal object PhoneCodeIds {
    fun view(source: PhoneJson, localByServerId: Map<String, String>): PhoneView {
        val serverIds = source.credentialIds?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        val local = serverIds?.mapNotNull { localByServerId[it] }
        val unseen = serverIds.orEmpty().filterNot { it in localByServerId }
        val phone = Phone(
            id = source.id,
            number = source.number,
            isPrimary = source.isPrimary,
            hasPin = source.hasPin,
            isVerified = source.isVerified == true,
            isDisabled = source.isDisabled,
            codeIds = local,
            hasCodesNotOnThisPhone = unseen.isNotEmpty(),
        )
        return PhoneView(phone, unseen)
    }

    fun csv(selection: PhoneSelection, serverIdByLocal: Map<String, String>, unseenServerIds: List<String>): String? = when (selection) {
        PhoneSelection.All -> null
        PhoneSelection.None -> ""
        is PhoneSelection.Chosen -> (selection.codeIds.mapNotNull { serverIdByLocal[it] } + unseenServerIds).distinct().joinToString(",")
    }
}
