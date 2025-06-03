package com.tii.dcsmartwatchcode

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tii.dcsmartwatchcode.viewmodel.HealthDataViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tii.dcsmartwatchcode.presentation.theme.DCSmartwatchCodeTheme
import androidx.compose.ui.platform.LocalConfiguration

@Composable
fun DashBoardApp (viewModel : HealthDataViewModel =viewModel()){
	val text by viewModel.text
	val tempText by viewModel.temptext
	val deviceParams = LocalConfiguration.current

	if (deviceParams.isScreenRound) {
		RoundLayout(text)
	} else {
		SquareLayout(text)
	}

	/* Column(modifier = Modifier.padding(16.dp),
	horizontalAlignment = Alignment.CenterHorizontally) {
		Text(text = tempText)

		Card(
			modifier = Modifier
				.padding(8.dp)
				.fillMaxWidth()
				.align(Alignment.CenterHorizontally)
			,

			) {
		DCSmartwatchCodeTheme {
			Box(
				modifier = Modifier
					.fillMaxSize()
					.background(androidx.wear.compose.material.MaterialTheme.colors.background),
				contentAlignment = Alignment.Center

			) {
				Text(
					text = text,
					modifier = Modifier.padding(16.dp),
					textAlign = TextAlign.Center,
					color = Color.White,
					style = MaterialTheme.typography.labelSmall
				)
			}
		}
	}*/
}
@Composable
fun RoundLayout(text: String) {
	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(Color.DarkGray),
		contentAlignment = Alignment.Center
	) {
		Text(text,
			modifier = Modifier.padding(16.dp),
			textAlign = TextAlign.Center,
			color = Color.White)
	}
}

@Composable
fun SquareLayout(text: String) {
	Column(
		modifier = Modifier
			.fillMaxSize()
			.background(Color.Black),
		verticalArrangement = Arrangement.Center,
		horizontalAlignment = Alignment.CenterHorizontally
	) {
		Text(text,
			modifier = Modifier.padding(16.dp),
			textAlign = TextAlign.Center,
			color = Color.White)
	}
}