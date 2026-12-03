package ai.captur.demoapp

import ai.captur.captursdk.api.camera.CapturPredictionDecision
import ai.captur.demoapp.ui.theme.CapturTheme
import ai.captur.demoapp.ui.theme.Ink
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
internal fun ImageReviewScreen(
    image: ImageBitmap,
    decision: CapturPredictionDecision,
    onRetake: () -> Unit,
    onUseImage: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Image(
            bitmap = image,
            contentDescription = "Captured frame",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                PillButton(
                    title = "Retake",
                    iconRes = R.drawable.ic_retake,
                    containerColor = Color.Black.copy(alpha = 0.58f),
                    contentColor = Color.White,
                    onClick = onRetake,
                )
                Spacer(modifier = Modifier.weight(1f))
                PillButton(
                    title = "Use Image",
                    iconRes = R.drawable.ic_check,
                    containerColor = Color.White,
                    contentColor = Ink,
                    onClick = onUseImage,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            ResultPanel(decision = decision)
        }
    }
}

@Composable
private fun PillButton(
    title: String,
    @DrawableRes iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
        )
    }
}

@Composable
private fun ResultPanel(decision: CapturPredictionDecision) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val textStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        Text(
            text = "Final Decision: ${decision.title ?: decision.value.displayName()}",
            style = textStyle,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Reason: ${decision.reasonCode?.displayName() ?: "Unavailable"}",
            style = textStyle,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun ImageReviewScreenPreview() {
    CapturTheme {
        ImageReviewScreen(
            image = ImageBitmap(width = 9, height = 16),
            decision = CapturPredictionDecision(
                value = "good",
                title = "Good",
                reasonCode = "parked_correctly",
            ),
            onRetake = {},
            onUseImage = {},
        )
    }
}
