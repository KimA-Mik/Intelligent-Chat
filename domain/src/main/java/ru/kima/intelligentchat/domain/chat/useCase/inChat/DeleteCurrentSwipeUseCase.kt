package ru.kima.intelligentchat.domain.chat.useCase.inChat

import ru.kima.intelligentchat.domain.chat.repository.MessageRepository
import ru.kima.intelligentchat.domain.common.ICResult

class DeleteCurrentSwipeUseCase(
    private val messageRepository: MessageRepository,
) {
    suspend operator fun invoke(messageId: Long): ICResult<Success, Error> {
        val message = messageRepository.getFullMessage(messageId)
            ?: return ICResult.Error(Error.IncorrectId)

        val activeSwipes = message.swipes.filterNot { it.deleted }
        if (activeSwipes.size < 2) return ICResult.Error(Error.FewSwipes)

        val swipe = activeSwipes.getOrNull(message.selectedSwipeIndex)
            ?: return ICResult.Error(Error.IncorrectSelectedSwipeId)

        val rawIndex = message.swipes.indexOfFirst { it.swipeId == swipe.swipeId }
        if (rawIndex < 0) return ICResult.Error(Error.IncorrectSelectedSwipeId)

        val updatedSwipes = message.swipes.toMutableList()
        updatedSwipes[rawIndex] = swipe.copy(deleted = true)

        val remainingActiveCount = activeSwipes.size - 1
        val updatedMessage = message.copy(
            selectedSwipeIndex = (message.selectedSwipeIndex - 1)
                .coerceIn(0, remainingActiveCount - 1),
            swipes = updatedSwipes
        )

        messageRepository.updateMessageWithSwipes(updatedMessage)
        return ICResult.Success(Success(swipe.swipeId))
    }

    sealed interface Error {
        data object IncorrectId : Error
        data object FewSwipes : Error
        data object IncorrectSelectedSwipeId : Error
    }

    data class Success(val deletedSwipeId: Long)
}