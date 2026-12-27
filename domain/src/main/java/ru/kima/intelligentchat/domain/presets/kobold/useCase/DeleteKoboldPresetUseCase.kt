package ru.kima.intelligentchat.domain.presets.kobold.useCase

import kotlinx.coroutines.flow.first
import ru.kima.intelligentchat.domain.preferences.horde.HordeStateRepository
import ru.kima.intelligentchat.domain.presets.kobold.model.KoboldPreset
import ru.kima.intelligentchat.domain.presets.kobold.repository.KoboldPresetRepository

class DeleteKoboldPresetUseCase(
    private val presetRepository: KoboldPresetRepository,
    private val hordeStateRepository: HordeStateRepository
) {
    suspend operator fun invoke(id: Long): KoboldPreset? {
        val presets = presetRepository.subscribeToPresets().first()
        if (presets.size <= 1) return null

        val preset = presets.find { it.id == id } ?: return null
        presetRepository.deletePreset(preset.id)

        val remaining = presets.filter { it.id != id }
        val firstRemaining = remaining.firstOrNull() ?: return null

        val selectedPresetId = hordeStateRepository.hordeState().first().selectedPreset
        if (selectedPresetId == id) {
            hordeStateRepository.selectPreset(firstRemaining.id)
            return firstRemaining
        }

        return remaining.find { it.id == selectedPresetId } ?: firstRemaining
    }
}
