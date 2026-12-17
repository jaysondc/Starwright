package com.starwright.game.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.starwright.game.logic.Charm
import com.starwright.game.ui.art.wren.WrenFigure
import com.starwright.game.ui.battle.svgPath
import com.starwright.game.ui.theme.Palette
import kotlin.math.sin

internal enum class CampPose { REST, SUPPER, POLISH, PACK }

/** A shared 360 by 180 stage keeps the rig's head aligned with the seated body. */
@Composable
internal fun Camp(pose: CampPose, friend: Charm?, modifier: Modifier = Modifier) {
    val time = rememberFrameClock()
    BoxWithConstraints(modifier.aspectRatio(2f)) {
        val u = maxWidth / 360
        Canvas(Modifier.fillMaxSize()) {
            val t = time.value / 1000f
            scale(size.width / 360, pivot = Offset.Zero) {
                val pack = pose == CampPose.PACK
                val gold = Color(0xFFFFBD64)
                val wood = Color(0xFF804335)
                val dark = Color(0xFF281B32)
                fun shape(path: String, color: Color) = drawPath(svgPath(path), color)
                fun line(x: Float, y: Float, a: Float, b: Float, c: Color, width: Float) =
                    drawLine(c, Offset(x,y), Offset(a,b), width, StrokeCap.Round)
                fun light(x: Float, y: Float, radius: Float, color: Color) {
                    val at = Offset(x,y)
                    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), at, radius), radius, at)
                }
                if (pack) {
                    shape("M0 0H360V180H0Z", Color(0xFF32213C))
                    shape("M0 0H200Q120 64 40 86L73 180H0Z M360 0H200Q260 62 320 86L280 180H360Z", Color(0xFF9B4944))
                    shape("M0 0H160L35 79L0 90Z M360 0H247L328 77L360 86Z", Color(0xFFBC6351))
                    line(0f,87f,41f,80f,gold,4f)
                    line(320f,81f,360f,89f,gold,4f)
                    line(67f,0f,67f,55f,gold,1f)
                    light(67f,64f,64f,Color(0xAAFF9651))
                    shape("M53 54L67 41L81 54L77 79H57Z",dark)
                    shape("M58 56H76L73 74H61Z",gold)
                } else {
                    for (i in 0..9) {
                        val x = if (i < 5) i * 17f else 360f - (i-5)*17f
                        translate(x, 30f + (i * 31 % 61)) {
                            shape("M0 0L-17 42L-9 39L-27 74L-16 70L-32 101H32L16 70L27 74L9 39L17 42Z",Color(0xFF212343))
                        }
                    }
                    shape("M16 140L82 43L142 58L186 143Z",Color(0xFF58394A))
                    shape("M16 140L82 43L123 139Z",Color(0xFFB66550))
                    shape("M47 140L82 51L91 139Z",dark)
                    line(16f,139f,88f,36f,gold,1.6f)
                }
                drawOval(Color(0xFF19192E),Offset(0f,114f),Size(360f,66f))
                light(203f,125f,123f,Color(0x87FF763D))
                drawOval(Color(0xFF633543),Offset(62f,120f),Size(231f,47f))
                drawOval(Color(0xFFAE5F47),Offset(68f,122f),Size(219f,42f),style=Stroke(2f))
                // Seated robe, folded knees and scarf.
                shape("M105 88Q125 66 148 88L161 115Q193 104 183 143Q128 156 89 137Z",Color(0xFF374D9B))
                shape("M125 107Q158 104 163 141H111Z",Color(0xFF5265BB))
                shape("M96 93Q130 101 152 86L148 100Q118 114 96 93Z",Palette.Teal)
                line(95f,135f,161f,144f,gold,2f)
                val handY = if (pack) 110f else 117f + 2f*sin(t*2)
                line(112f,104f,151f,handY,Color(0xFF283A80),14f)
                line(111f,101f,151f,handY-3,Color(0xFF566BC2),8f)
                if (pose == CampPose.POLISH) {
                    line(88f,147f,222f,60f,wood,6f)
                    line(88f,145f,222f,58f,gold,2f)
                    light(222f,58f,34f,gold)
                    drawPath(starPath(222f,58f,16f,7f), Palette.GoldPale)
                    translate(8f*sin(t*2),-5f*sin(t*2)) {
                        shape("M137 94L158 92L172 114L147 122Z",Palette.Teal)
                        drawCircle(Color(0xFFFFCEAD),6f,Offset(149f,105f))
                    }
                } else drawCircle(Color(0xFFFFCEAD),6f,Offset(151f,handY))
                if (pack) {
                    shape("M172 115L165 62Q211 35 281 63L272 116Z",wood)
                    shape("M179 109L174 67Q218 46 272 68L265 109Z",dark)
                    shape("M146 106L278 106L268 158L151 158Z",wood)
                    shape("M146 106H278V115H146Z M151 150H268V158H151Z M162 110H170V153H162Z M249 110H257V153H249Z",gold)
                    drawRoundRect(dark,Offset(198f,110f),Size(24f,25f),CornerRadius(5f))
                    drawCircle(gold,5f,Offset(210f,121f))
                    light(209f,99f,55f,Color(0xBFFFCC55))
                    for (i in 0..4) drawPath(starPath(160f+24*i,91f-10*sin(t+i),5f,2f),Palette.GoldPale)
                } else {
                    val fire = 222f
                    light(fire,126f,87f+5*sin(t*6),Color(0x9BFF903D))
                    line(193f,156f,247f,143f,wood,10f)
                    line(198f,142f,252f,157f,wood,10f)
                    drawCircle(gold,4f,Offset(252f,157f))
                    scale(1f,1f+.08f*sin(t*8),Offset(fire,150f)) {
                        shape("M220 150Q189 144 207 111L211 125Q227 103 218 86Q240 108 233 127L243 114Q251 150 220 150Z",Color(0xFFFF753C))
                        shape("M222 150Q205 147 221 117Q220 130 231 132Q240 148 222 150Z", Color(0xFFFFEE95))
                    }
                    repeat(11) { i ->
                        val q = (t*.52f + i*.317f)%1f
                        drawCircle(gold.copy(alpha=1-q),1.7f,Offset(fire+16*sin(t+i*2)+q*20,128-87*q))
                    }
                    if (pose == CampPose.SUPPER) {
                        line(151f,handY,229f,92f,gold,2f)
                        rotate(-16f,Offset(225f,92f)) {
                            drawRoundRect(Palette.Ivory,Offset(216f,86f),Size(14f,12f),CornerRadius(3f))
                        }
                    } else if (pose == CampPose.REST) {
                        drawCircle(gold,6f,Offset(164f,handY),style=Stroke(3f))
                        drawRoundRect(Palette.Teal,Offset(150f,handY-9),Size(15f,18f),CornerRadius(4f))
                        repeat(3) { i -> drawCircle(Color.White.copy(alpha=.4f-.1f*i),2f,Offset(156f+sin(t+i)*3,handY-14-6*i)) }
                    }
                }
                if (friend != null) translate(283f,104f+sin(t*2)*3) {
                    if (friend == Charm.WICK) {
                        light(18f,14f,34f,gold)
                        for (sign in listOf(-1,1)) rotate(sign*(24f+10*sin(t*5)),Offset(18f,15f)) {
                            drawOval(Palette.GoldPale,Offset(if(sign<0) 0f else 18f,0f),Size(18f,23f))
                        }
                        drawCircle(wood,9f,Offset(18f,16f))
                    } else {
                        shape("M0 0L10 7H26L36 0V25Q18 48 0 25Z",wood)
                        for (x in listOf(10f,26f)) drawCircle(gold,8f,Offset(x,16f))
                    }
                    for (x in listOf(14f,22f)) drawCircle(Palette.Night,2f,Offset(x,16f))
                }
            }
        }
        WrenFigure(Modifier.offset(u*84,u*23).size(u*83), headOnly = true)
    }
}
