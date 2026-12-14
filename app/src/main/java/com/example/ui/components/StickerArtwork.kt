package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.SurfaceWhite

/**
 * Maps every Nusantara sticker ID and Papan Stiker stamp ID to its bundled
 * 100%-inanimate die-cut paper-craft WebP illustration.
 */
@DrawableRes
fun stickerDrawableRes(id: String): Int = when (id) {
    // 24 Nusantara collectible stickers
    "st_pinisi", "st_komodo" -> R.drawable.st_pinisi
    "st_istiqlal" -> R.drawable.st_istiqlal
    "st_baiturrahman" -> R.drawable.st_baiturrahman
    "st_klepon" -> R.drawable.st_klepon
    "st_kelapa", "st_cendrawasih" -> R.drawable.st_kelapa
    "st_pena" -> R.drawable.st_pena
    "st_monas" -> R.drawable.st_monas
    "st_rendang" -> R.drawable.st_rendang
    "st_terumbu", "st_penyu" -> R.drawable.st_terumbu
    "st_kurma" -> R.drawable.st_kurma
    "st_toba" -> R.drawable.st_toba
    "st_sate" -> R.drawable.st_sate
    "st_rajaampat" -> R.drawable.st_rajaampat
    "st_madu" -> R.drawable.st_madu
    "st_martabak" -> R.drawable.st_martabak
    "st_bromo" -> R.drawable.st_bromo
    "st_batik", "st_jalak" -> R.drawable.st_batik
    "st_kitab" -> R.drawable.st_kitab
    "st_soto" -> R.drawable.st_soto
    "st_gadang" -> R.drawable.st_gadang
    "st_anggrek", "st_gajah" -> R.drawable.st_anggrek
    "st_zaitun" -> R.drawable.st_zaitun
    "st_lentera" -> R.drawable.st_lentera
    "st_kebunteh" -> R.drawable.st_kebunteh

    // Papan Stiker (Scrapbook) stamp IDs -> matching die-cut paper-craft stickers
    "perahu_origami" -> R.drawable.st_pinisi
    "pesawat_kertas" -> R.drawable.st_kelapa
    "pena_ilmu" -> R.drawable.st_pena
    "bintang_geometri" -> R.drawable.st_lentera
    "kitab_terbuka" -> R.drawable.st_kitab
    "pohon_zaitun" -> R.drawable.st_zaitun
    "lentera_ilmu" -> R.drawable.st_gadang
    "roket_krayon" -> R.drawable.st_anggrek
    "masjid_kertas" -> R.drawable.st_istiqlal
    "gunung_biru" -> R.drawable.st_bromo
    "buah_kurma" -> R.drawable.st_kurma
    "awan_kertas" -> R.drawable.st_rendang

    else -> R.drawable.st_lentera
}

@DrawableRes
fun scrapbookSceneDrawableRes(sceneId: String): Int = when (sceneId) {
    "pantai" -> R.drawable.ill_scene_beach
    "perpus" -> R.drawable.ill_scene_classroom
    "masjid" -> R.drawable.ill_map_bg
    else -> R.drawable.ill_scene_sawah
}

@Composable
fun NusantaraStickerArtwork(
    stickerId: String,
    unlocked: Boolean,
    contentDescription: String?,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = stickerDrawableRes(stickerId)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = if (unlocked) null else ColorFilter.tint(InkNavy.copy(alpha = 0.16f)),
            modifier = Modifier.fillMaxSize()
        )
        if (!unlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(26.dp)
                    .background(SurfaceWhite, CircleShape)
                    .border(1.5.dp, InkNavy.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Terkunci",
                    tint = InkPurpleMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
