package com.busly.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Blue = Color(0xFF2563EB)
val DeepBlue = Color(0xFF1E3A8A)
val Sky = Color(0xFFDBEAFE)
val Ink = Color(0xFF0F172A)
val Soft = Color(0xFF64748B)
val Warn = Color(0xFFF59E0B)

/** Bubbly font. To use Fredoka/Baloo later, see the guide (optional step). */
val Bubbly: FontFamily = FontFamily.Default

@Composable fun BuslyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, onPrimary = Color.White,
        secondary = Color(0xFF22D3EE), background = Color(0xFFF4F8FF), surface = Color.White), content = content)
}

@Composable fun Screen(scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Sky, Color(0xFFF4F8FF), Color.White)))) {
        val base = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        Column(if (scroll) base.verticalScroll(rememberScrollState()).padding(22.dp) else base.padding(22.dp), content = content)
    }
}

@Composable fun Gap(h: Int) = Spacer(Modifier.height(h.dp))

@Composable fun H1(t: String, color: Color = Ink) =
    Text(t, color = color, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp)

@Composable fun P(t: String, color: Color = Soft, size: Int = 15) =
    Text(t, color = color, fontSize = size.sp, lineHeight = (size + 6).sp)

@Composable fun Logo(size: Dp) =
    Image(painterResource(R.drawable.busly_logo), contentDescription = "BUSLY logo",
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)))

@Composable fun SoftCard(modifier: Modifier = Modifier, selected: Boolean = false, onClick: (() -> Unit)? = null,
                         content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    var m = modifier.fillMaxWidth().shadow(5.dp, shape).clip(shape).background(if (selected) Blue else Color.White)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(18.dp), content = content)
}

@Composable fun OptionCard(emoji: String, title: String, sub: String, selected: Boolean = false, onClick: () -> Unit) {
    val fg = if (selected) Color.White else Ink
    SoftCard(selected = selected, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 30.sp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, color = fg, fontFamily = Bubbly, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(sub, color = if (selected) Color.White.copy(alpha = .85f) else Soft, fontSize = 13.sp)
            }
        }
    }
}

@Composable fun BigButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().height(58.dp), enabled = enabled, shape = RoundedCornerShape(29.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
        Text(text, fontFamily = Bubbly, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
    }

@Composable fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(modifier.clip(shape).background(if (selected) Blue else Color.White)
        .border(1.5.dp, if (selected) Blue else Sky, shape).clickable(onClick = onClick).padding(vertical = 14.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = if (selected) Color.White else Ink, fontWeight = FontWeight.Bold, fontFamily = Bubbly)
    }
}

@Composable fun Dots(step: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0 until total) Box(Modifier.height(8.dp).width(if (i == step) 28.dp else 8.dp)
            .clip(RoundedCornerShape(50)).background(if (i <= step) Blue else Sky))
    }
}
