package ru.kima.intelligentchat.domain.presets.kobold.useCase

import ru.kima.intelligentchat.domain.presets.kobold.model.KoboldPreset
import ru.kima.intelligentchat.domain.presets.kobold.repository.KoboldPresetRepository

class InsertKoboldPresetUseCase(
    private val repository: KoboldPresetRepository
) {
    suspend operator fun invoke(preset: KoboldPreset): Long {
        val newPreset = if (preset.id == 0L) {
            preset
        } else {
            preset.copy(id = 0L)
        }
        return repository.insertPreset(newPreset)
    }
}
