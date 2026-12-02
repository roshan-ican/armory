package com.armory.kiosk.data

data class Slot(val no: Int, val reading: Int, val takenBy: String, val available: Boolean, val requestedBy: String = "", val disabled: Boolean = false)

data class Locker(
    val id: Long,
    val name: String,
    val location: String,
    val kind: String,
    val online: Boolean,
    val available: Int,
    val slots: List<Slot>,
)

data class Chosen(val no: Int, val status: String)

data class SlotReading(val no: Int, val reading: Int, val disabled: Boolean = false)

data class GunRequest(
    val id: Long,
    val status: String,
    val kind: String,
    val lockerName: String,
    val slotNo: Int,
    val chosen: List<Chosen>,
    val slots: List<SlotReading>,
    val wrong: List<Int>,
    val closeNote: String = "",
    val closed: Boolean = false,
    val returnState: String = "",
) {
    fun chosenNos(status: String? = null): List<Int> =
        chosen.filter { status == null || it.status == status }.map { it.no }
}

data class CloseResult(val ok: Boolean, val problems: List<String>)

data class Person(
    val name: String,
    val greeting: String = "",
    val maintenance: Boolean = false,
    val say: String = "",
    val maintenanceStatus: String = "",
    val greetingAr: String = "",
    val sayAr: String = "",
    val selfEntry: Boolean = false,
)

data class Line(val en: String, val ar: String = "")

data class MaintLocker(val id: Long, val name: String, val kind: String, val capacity: Int, val slots: List<SlotReading>)

data class MaintJob(val id: Long, val status: String)

data class MaintState(val job: MaintJob?, val lockers: List<MaintLocker>)

class ApiException(val status: Int, message: String) : Exception(message)
