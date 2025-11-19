package com.menagerie.scrollbar.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.menagerie.scrollbar.model.ShopperCard

@Composable
fun Carousel(cards: List<ShopperCard>) {
    LazyRow {
        items(cards) {
            card -> ShopperCardItem(card = card)
        }
    }
}

@Composable
fun ShopperCardItem(card: ShopperCard) {
    Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(bitmap = card.barcode.asImageBitmap(), contentDescription = card.label)
        Text(text = card.label)
    }
}