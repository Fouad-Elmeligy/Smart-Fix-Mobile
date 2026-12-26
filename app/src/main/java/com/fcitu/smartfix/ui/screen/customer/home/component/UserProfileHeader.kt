package com.fcitu.smartfix.ui.screen.customer.home.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.text.Text
import com.fcitu.smartfix.ui.screen.customer.home.UserProfileState

@Composable
fun UserProfileHeader(userState: UserProfileState, modifier: Modifier = Modifier) {
    when (userState) {
        is UserProfileState.Error -> {
            Row(
                modifier = modifier
                    .padding(vertical = 12.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Failed Loading User Info",
                    style = TextStyle(
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 24.sp
                    )
                )
            }
        }

        is UserProfileState.Loading -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(50.dp)
                        .padding(top = 30.dp),
                    color = Color.White,
                    strokeWidth = 5.dp,
                    trackColor = Color(0xFFFF4501)
                )
            }
        }

        is UserProfileState.Success -> {
            Row(
                modifier = modifier
                    .padding(vertical = 12.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(0.5f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Hello ${userState.user.firstName}",
                        style = TextStyle(
                            color = Color(0xFF1C1B1F),
                            fontWeight = FontWeight.Black,
                            fontSize = 30.sp,
                            lineHeight = 32.sp
                        )

                    )
                    Text(
                        text = "Delivery to: ${userState.user.address.fullAddress}",
                        style = TextStyle(
                            color = Color.Black,
                            fontWeight = FontWeight.Medium,
                            fontSize = 17.sp,
                            lineHeight = 20.sp
                        )
                    )
                }
                //------Profile Photo--------------------------
                ProfilePhoto(userState.user.profilePhotoLocalPath)

            }
        }
    }

}

//-----------------Profile Photo Composable---------------------
@Composable
fun ProfilePhoto(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    borderWidth: Dp? = null,
    imageSize: Dp? = null
) {
    val imageModifier = modifier
        .size(imageSize ?: 80.dp)
        .clip(CircleShape)
        .border(
            width = borderWidth ?: 5.dp,
            color = borderColor ?: Color.White,
            shape = CircleShape
        )
    // The profile photo is stored as a local file path — wrap it in File so Coil can load it.
    val model = remember(imageUrl) {
        when {
            imageUrl.isNullOrBlank() -> null
            imageUrl.startsWith("/") -> File(imageUrl)
            else -> imageUrl
        }
    }
    if (model == null) {
        Image(
            painter = painterResource(R.drawable.avatar),
            contentDescription = "Profile Icon",
            contentScale = ContentScale.Fit,
            modifier = imageModifier,
        )
    } else {
        AsyncImage(
            model = model,
            contentDescription = "Profile Photo",
            contentScale = ContentScale.Fit,
            modifier = imageModifier,
        )
    }
}
