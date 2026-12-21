package org.fossify.messages.helpers

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.adapters.ConversationsAdapter
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.deleteConversation

/** Swipe right to pin or unpin a conversation, swipe left to delete it (after confirming). */
class ConversationSwipe(private val activity: SimpleActivity) :
    ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = activity.resources.displayMetrics.density

    private fun conversationAt(list: RecyclerView, holder: RecyclerView.ViewHolder) =
        (list.adapter as? ConversationsAdapter)?.currentList?.getOrNull(holder.bindingAdapterPosition)

    private fun isPinned(threadId: Long) =
        activity.config.pinnedConversations.contains(threadId.toString())

    override fun getSwipeDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        // No swiping while conversations are being selected
        val selecting = (0 until recyclerView.childCount).any { recyclerView.getChildAt(it).isSelected }
        return if (selecting) 0 else super.getSwipeDirs(recyclerView, viewHolder)
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ) = false

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val list = viewHolder.itemView.parent as? RecyclerView ?: return
        val conversation = conversationAt(list, viewHolder) ?: return
        // Slide the row back; the list reloads if something changes
        list.adapter?.notifyItemChanged(viewHolder.bindingAdapterPosition)

        if (direction == ItemTouchHelper.RIGHT) {
            if (isPinned(conversation.threadId)) {
                activity.config.removePinnedConversations(listOf(conversation))
            } else {
                activity.config.addPinnedConversations(listOf(conversation))
            }
            refreshConversations()
        } else {
            val item = activity.resources.getQuantityString(R.plurals.delete_conversations, 1, 1)
            val question = activity.getString(org.fossify.commons.R.string.deletion_confirmation, item)
            ConfirmationDialog(activity, question) {
                ensureBackgroundThread {
                    activity.deleteConversation(conversation.threadId)
                    activity.notificationManager.cancel(conversation.threadId.hashCode())
                    refreshConversations()
                }
            }
        }
    }

    override fun onChildDraw(
        c: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean
    ) {
        val row = viewHolder.itemView
        if (dX != 0f) {
            val toRight = dX > 0
            val pinned = conversationAt(recyclerView, viewHolder)?.let { isPinned(it.threadId) } == true
            val label = if (!toRight) "Delete" else if (pinned) "Unpin" else "Pin"
            val left = if (toRight) row.left.toFloat() else row.right + dX
            val right = if (toRight) row.left + dX else row.right.toFloat()

            paint.color = (if (toRight) "#FF9500" else "#FF3B30").toColorInt()
            c.drawRect(left, row.top.toFloat(), right, row.bottom.toFloat(), paint)

            paint.color = Color.WHITE
            paint.textSize = 16 * density
            paint.textAlign = if (toRight) Paint.Align.LEFT else Paint.Align.RIGHT
            val x = if (toRight) row.left + 20 * density else row.right - 20 * density
            c.save()
            c.clipRect(left, row.top.toFloat(), right, row.bottom.toFloat())
            c.drawText(label, x, (row.top + row.bottom) / 2f + 6 * density, paint)
            c.restore()
        }
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
    }
}
