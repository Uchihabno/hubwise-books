package com.hubwise.books.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.hubwise.books.domain.Book
import com.hubwise.books.domain.ReadingStatus
import com.hubwise.books.ui.components.AppButton
import com.hubwise.books.ui.components.AppIcons
import com.hubwise.books.ui.components.BookCover
import com.hubwise.books.ui.components.StatusBadge
import com.hubwise.books.ui.theme.HubWiseTheme

/**
 * MEL-01 · "Próximo da fila": aparece no Início e no Player ao terminar um livro.
 * Não começa sozinho (quem dormiu ouvindo não leva susto); o botão começa.
 */
@Composable
fun NextInQueueCard(book: Book, queuePos: Int?, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val c = HubWiseTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book.title, book.author, book.cover, bookId = book.id, width = 44.dp, showText = false, decorative = true)
        Spacer(Modifier.width(12.dp))
        // um só item para o TalkBack: "Próximo da fila: <título>"; o botão fica separado
        Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = "Próximo da fila: ${book.title}" }) {
            StatusBadge(ReadingStatus.QUEUED, queuePos = queuePos, showLabel = false)
            Text("Próximo da fila", style = MaterialTheme.typography.labelSmall, color = c.text2)
            Text(book.title, style = MaterialTheme.typography.labelLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        AppButton("Começar", onStart, icon = AppIcons.Headphones, small = true)
    }
}
