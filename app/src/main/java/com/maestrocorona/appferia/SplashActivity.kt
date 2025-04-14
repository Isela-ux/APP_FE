package com.maestrocorona.appferia

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SplashScreen {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
    }
}

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(3000)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF7B001C)) // Fondo rojo vino
    ) {
        BubbleAnimation() // Burbujas doradas animadas

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.evento_fe),
                contentDescription = "PARROQUIA DE LA NATIVIDAD DE MARIA",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(200.dp)
                    .clip(RoundedCornerShape(100.dp))
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "La Natividad de María",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = Color.White
            )
        }
    }
}

@Composable
fun BubbleAnimation() {
    val bubbles = remember {
        List(20) {
            BubbleData(
                x = Random.nextFloat(),
                size = Random.nextInt(20, 80),
                speed = Random.nextInt(2000, 5000),
                alpha = Random.nextFloat().coerceIn(0.2f, 0.6f)
            )
        }
    }

    bubbles.forEach { bubble ->
        val yOffset = remember { Animatable(1f) }

        LaunchedEffect(bubble) {
            while (true) {
                yOffset.snapTo(1f)
                yOffset.animateTo(
                    targetValue = -0.2f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(bubble.speed, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = bubble.x * size.width
                    translationY = yOffset.value * size.height
                    alpha = bubble.alpha
                    scaleX = bubble.size / 100f
                    scaleY = bubble.size / 100f
                }
                .background(Color(0xFFFFD700), shape = CircleShape) // Dorado
        )
    }
}

data class BubbleData(
    val x: Float,
    val size: Int,
    val speed: Int,
    val alpha: Float
)
