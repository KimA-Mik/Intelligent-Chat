package ru.kima.intelligentchat.presentation.connection.presets.horde.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.kima.intelligentchat.domain.horde.useCase.SelectActiveHordePresetUseCase
import ru.kima.intelligentchat.domain.presets.kobold.model.KoboldPreset
import ru.kima.intelligentchat.domain.presets.kobold.useCase.DeleteKoboldPresetUseCase
import ru.kima.intelligentchat.domain.presets.kobold.useCase.GetKoboldPresetUseCase
import ru.kima.intelligentchat.domain.presets.kobold.useCase.InsertKoboldPresetUseCase
import ru.kima.intelligentchat.domain.presets.kobold.useCase.SubscribeToKoboldPresetsUseCase
import ru.kima.intelligentchat.domain.presets.kobold.useCase.UpdateKoboldPresetUseCase
import ru.kima.intelligentchat.domain.utils.clipIntToRange
import ru.kima.intelligentchat.domain.utils.swap
import ru.kima.intelligentchat.presentation.connection.presets.horde.edit.events.UserEvent
import kotlin.math.abs
import kotlin.math.sign

class HordePresetEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val updateKoboldPreset: UpdateKoboldPresetUseCase,
    private val insertKoboldPreset: InsertKoboldPresetUseCase,
    private val deleteKoboldPreset: DeleteKoboldPresetUseCase,
    private val selectActiveHordePreset: SelectActiveHordePresetUseCase,
    getKoboldPreset: GetKoboldPresetUseCase,
    subscribeToKoboldPresets: SubscribeToKoboldPresetsUseCase
) : ViewModel() {
    private val _preset = MutableStateFlow(KoboldPreset())
    private val saveAsDialog = MutableStateFlow(false)
    private val saveAsName = MutableStateFlow("")
    private val deleteDialog = MutableStateFlow(false)
    val state = combine(
        _preset,
        saveAsDialog,
        saveAsName,
        deleteDialog,
        subscribeToKoboldPresets()
    ) { preset, saveAsDialog, saveAsName, deleteDialog, presets ->
        if (preset.id == 0L) {
            HordePresetEditScreenState.NoPreset
        } else {
            HordePresetEditScreenState.Preset(
                preset = preset,
                saveAsDialog = saveAsDialog,
                saveAsName = saveAsName,
                deleteDialog = deleteDialog,
                canDelete = presets.size > 1
            )
        }
    }

    init {
        val id = savedStateHandle.get<String>(PRESET_ID_KEY)?.toLongOrNull()
        id?.let {
            viewModelScope.launch {
                val preset = getKoboldPreset(it)
                    ?: return@launch
                _preset.value = preset
            }
        }
    }

    fun onEvent(event: UserEvent) {
        when (event) {
            UserEvent.SavePreset -> onSavePreset()
            UserEvent.SaveAs -> onSaveAs()
            is UserEvent.UpdateSaveAsName -> saveAsName.value = event.name
            UserEvent.AcceptSaveAsDialog -> onAcceptSaveAsDialog()
            UserEvent.DismissSaveAsDialog -> saveAsDialog.value = false
            UserEvent.DeletePreset -> onDeletePreset()
            UserEvent.AcceptDeletePresetDialog -> onAcceptDeletePresetDialog()
            UserEvent.DismissDeletePresetDialog -> deleteDialog.value = false
            is UserEvent.EditTitle -> onEditTitle(event.title)
            is UserEvent.EditTemperature -> onEditTemperature(event.temperature)
            is UserEvent.EditTopK -> onEditTopK(event.topK)
            is UserEvent.EditTopP -> onEditTopP(event.topP)
            is UserEvent.EditTypical -> onEditTypical(event.typical)
            is UserEvent.EditMinP -> onEditMinP(event.minP)
            is UserEvent.EditTopA -> onEditTopA(event.topA)
            is UserEvent.EditTailFreeSampling -> onEditTailFreeSampling(event.tailFreeSampling)
            is UserEvent.EditRepetitionPenalty -> onEditRepetitionPenalty(event.repetitionPenalty)
            is UserEvent.EditRepetitionPenaltyRange -> onEditRepetitionPenaltyRange(event.repetitionPenaltyRange)
            is UserEvent.EditRepetitionPenaltySlope -> onEditRepetitionPenaltySlope(event.repetitionPenaltySlope)
            is UserEvent.EditMirostatMode -> onEditMirostatMode(event.mode)
            is UserEvent.EditMirostatTau -> onEditMirostatTau(event.tau)
            is UserEvent.EditMirostatEta -> onEditMirostatEta(event.eta)
            is UserEvent.StartMoveSampler -> onStartMoveSampler(event.startIndex, event.elementSize)
            is UserEvent.MoveSampler -> onMoveSampler(event.offset)
        }
    }

    private fun onSavePreset() = viewModelScope.launch {
        updateKoboldPreset(_preset.value)
    }

    private fun onSaveAs() {
        val preset = _preset.value
        if (preset.id == 0L) return

        saveAsName.value = preset.name
        saveAsDialog.value = true
    }

    private fun onAcceptSaveAsDialog() = viewModelScope.launch {
        saveAsDialog.value = false

        val name = saveAsName.value
        if (name.isBlank()) return@launch

        val newId = insertKoboldPreset(
            _preset.value.copy(id = 0L, name = name)
        )
        if (newId <= 0L) return@launch

        selectActiveHordePreset(newId)
        _preset.value = _preset.value.copy(id = newId, name = name)
        savedStateHandle[PRESET_ID_KEY] = newId.toString()
    }

    private fun onDeletePreset() {
        if (_preset.value.id == 0L) return
        deleteDialog.value = true
    }

    private fun onAcceptDeletePresetDialog() = viewModelScope.launch {
        deleteDialog.value = false

        val preset = _preset.value
        if (preset.id == 0L) return@launch

        val newActivePreset = deleteKoboldPreset(preset.id) ?: return@launch
        _preset.value = newActivePreset
        savedStateHandle[PRESET_ID_KEY] = newActivePreset.id.toString()
    }

    private fun onEditTitle(newTitle: String) {
        val preset = _preset.value.copy(
            name = newTitle
        )
        _preset.value = preset
    }

    private fun onEditTemperature(temperature: Float) {
        val preset = _preset.value.copy(
            temperature = temperature
        )
        _preset.value = preset
    }

    private fun onEditTopK(topK: Int) {
        val preset = _preset.value.copy(
            topK = topK
        )
        _preset.value = preset
    }

    private fun onEditTopP(topP: Float) {
        val preset = _preset.value.copy(
            topP = topP
        )
        _preset.value = preset
    }

    private fun onEditTypical(typicalP: Float) {
        val preset = _preset.value.copy(
            typical = typicalP
        )
        _preset.value = preset
    }

    private fun onEditMinP(minP: Float) {
        val preset = _preset.value.copy(
            minP = minP
        )
        _preset.value = preset
    }

    private fun onEditTopA(topA: Float) {
        val preset = _preset.value.copy(
            topA = topA
        )
        _preset.value = preset
    }

    private fun onEditTailFreeSampling(tailFreeSampling: Float) {
        val preset = _preset.value.copy(
            tailFreeSampling = tailFreeSampling
        )
        _preset.value = preset
    }

    private fun onEditRepetitionPenalty(repetitionPenalty: Float) {
        val preset = _preset.value.copy(
            repetitionPenalty = repetitionPenalty
        )
        _preset.value = preset
    }

    private fun onEditRepetitionPenaltyRange(repetitionPenaltyRange: Int) {
        val preset = _preset.value.copy(
            repetitionPenaltyRange = repetitionPenaltyRange
        )
        _preset.value = preset
    }

    private fun onEditRepetitionPenaltySlope(repetitionPenaltySlope: Float) {
        val preset = _preset.value.copy(
            repetitionPenaltySlope = repetitionPenaltySlope
        )
        _preset.value = preset
    }

    private fun onEditMirostatMode(mode: Int) {
        val preset = _preset.value.copy(
            mirostat = mode
        )
        _preset.value = preset
    }

    private fun onEditMirostatTau(tau: Float) {
        val preset = _preset.value.copy(
            mirostatTau = tau
        )
        _preset.value = preset
    }

    private fun onEditMirostatEta(eta: Float) {
        val preset = _preset.value.copy(
            mirostatEta = eta
        )
        _preset.value = preset
    }

    private var _elementSize = 0
    private var _samplerIndex = 0
    private fun onStartMoveSampler(startIndex: Int, elementSize: Int) {
        _samplerIndex = startIndex
        _elementSize = elementSize
    }

    private fun onMoveSampler(offset: Int) {
        if (abs(offset) < _elementSize) return

        val preset = _preset.value
        var newIndex = _samplerIndex + offset.sign
        newIndex = newIndex.clipIntToRange(0, preset.samplerOrder.lastIndex)
        if (newIndex == _samplerIndex) return

        val newSamplerOrder = preset.samplerOrder.toMutableList()
        newSamplerOrder.swap(_samplerIndex, newIndex)
        _samplerIndex = newIndex

        _preset.value = preset.copy(
            samplerOrder = newSamplerOrder
        )
    }

    companion object {
        private const val PRESET_ID_KEY = "presetId"
    }
}