package com.example.rl_v1.ui.theme.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.components.AppInputTextField
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.LargeButtonSecondary
import com.example.rl_v1.ui.theme.components.ScreenHeader

/**
 * Lets an owner change the details of one of their campsites. Laid out like
 * [CampsiteRegistrationScreen], pre-filled with [campsite]'s current values.
 *
 * @param onSave called with the edited campsite when no new photo was picked (and as the
 *   fallback when [onSaveWithImage] is not given).
 * @param onCancel leave without saving (Cancel button and system back).
 * @param onSaveWithImage when given, called instead of [onSave] with the edited campsite and the
 *   newly picked local photo to upload, or null when the photo was not replaced. The edited
 *   campsite's imageUrl is already the existing URL (unchanged) or null (removed).
 * @param message feedback from the ViewModel (e.g. "Saving...", upload errors), shown like on
 *   the register screen.
 */
@Composable
fun CampsiteEditScreen(
    campsite: Campsite,
    onSave: (Campsite) -> Unit,
    onCancel: () -> Unit,
    onSaveWithImage: ((edited: Campsite, newImage: Uri?) -> Unit)? = null,
    message: String? = null
) {
    BackHandler(onBack = onCancel)

    // Keyed by id so live updates to the campsite don't wipe what's being typed.
    var form by remember(campsite.id) { mutableStateOf(CampsiteForm.from(campsite)) }
    var error by remember { mutableStateOf<String?>(null) }

    // What the photo frame shows: the current download URL, a newly picked local Uri, or null.
    var imageUrl by rememberSaveable(campsite.id) {
        mutableStateOf(campsite.imageUrl?.takeIf { it.isNotBlank() })
    }
    // True while imageUrl is a newly picked local photo that still needs uploading.
    var imagePicked by rememberSaveable(campsite.id) { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item { ScreenHeader(text = "Edit Campsite") }
        item {
            AppInputTextField(value = form.name, onValueChange = { form = form.copy(name = it) },
                label = "Name", placeholder = "Campsite name")
        }
        item {
            CampsiteImageField(
                imageUrl = imageUrl,
                onImagePicked = { imageUrl = it.toString(); imagePicked = true },
                onImageRemoved = { imageUrl = null; imagePicked = false }
            )
        }
        item {
            AppInputTextField(value = form.location, onValueChange = { form = form.copy(location = it) },
                label = "Location", placeholder = "Canmore, Alberta")
        }
        item {
            AppInputTextField(value = form.description, onValueChange = { form = form.copy(description = it) },
                label = "Description", placeholder = "What makes it special", singleLine = false)
        }
        item {
            AppInputTextField(value = form.amenities, onValueChange = { form = form.copy(amenities = it) },
                label = "Amenities and tags", placeholder = "Firepit, Cookhouse (separate with commas)")
        }
        item {
            AppInputTextField(value = form.maxOccupancy, onValueChange = { form = form.copy(maxOccupancy = it) },
                label = "Maximum guests", placeholder = "6",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        item {
            AppInputTextField(value = form.pricePerNight, onValueChange = { form = form.copy(pricePerNight = it) },
                label = "Nightly price (CAD)", placeholder = "65.00",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        item {
            AppInputTextField(value = form.availableFrom, onValueChange = { form = form.copy(availableFrom = it) },
                label = "Available from (optional)", placeholder = "2027-05-01")
        }
        item {
            AppInputTextField(value = form.availableTo, onValueChange = { form = form.copy(availableTo = it) },
                label = "Available to (optional)", placeholder = "2027-09-30")
        }
        // Not on the register form, but kept so owners can still change the map location.
        item {
            AppInputTextField(value = form.latitude, onValueChange = { form = form.copy(latitude = it) },
                label = "Latitude (optional)", placeholder = "51.0891",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        item {
            AppInputTextField(value = form.longitude, onValueChange = { form = form.copy(longitude = it) },
                label = "Longitude (optional)", placeholder = "-115.3441",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        item {
            AppInputTextField(value = form.rules, onValueChange = { form = form.copy(rules = it) },
                label = "Rules", placeholder = "Quiet hours 10 pm to 7 am", singleLine = false)
        }
        item {
            AppInputTextField(value = form.cancellationPolicy,
                onValueChange = { form = form.copy(cancellationPolicy = it) },
                label = "Cancellation policy", placeholder = "Free cancellation up to 7 days before",
                singleLine = false)
        }

        (error ?: message)?.let { text ->
            item { Text(text, color = Color.Red) }
        }

        item {
            LargeButtonPrimary("Save", onClick = {
                form.applyTo(campsite)
                    .onSuccess { applied ->
                        error = null
                        val newImage = if (imagePicked) imageUrl?.let(Uri::parse) else null
                        // A new photo replaces the URL after upload; until then keep the old one.
                        val edited = applied.copy(
                            imageUrl = if (newImage != null) campsite.imageUrl else imageUrl
                        )
                        val saveWithImage = onSaveWithImage
                        if (saveWithImage != null) saveWithImage(edited, newImage) else onSave(edited)
                    }
                    .onFailure { error = it.message }
            })
        }
        item {
            LargeButtonSecondary("Cancel", onClick = onCancel)
        }
    }
}

/* =======================================================================================
// Old CampsiteEditScreen kept for reference


/** Lets an owner change the details of one of their campsites. */
@Composable
fun CampsiteEditScreen(
    campsite: Campsite,
    onSave: (Campsite) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    // Keyed by id so live updates to the campsite don't wipe what's being typed.
    var form by remember(campsite.id) { mutableStateOf(CampsiteForm.from(campsite)) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Edit campsite", style = MaterialTheme.typography.headlineSmall)

        FormField("Name", form.name) { form = form.copy(name = it) }
        FormField("Location", form.location) { form = form.copy(location = it) }
        FormField("Maximum occupancy", form.maxOccupancy, KeyboardType.Number) {
            form = form.copy(maxOccupancy = it)
        }
        FormField("Price per night", form.pricePerNight, KeyboardType.Decimal) {
            form = form.copy(pricePerNight = it)
        }
        FormField("Description", form.description, minLines = 3) {
            form = form.copy(description = it)
        }
        FormField("Amenities (separate with commas)", form.amenities) {
            form = form.copy(amenities = it)
        }
        FormField("Latitude (optional)", form.latitude, KeyboardType.Decimal) {
            form = form.copy(latitude = it)
        }
        FormField("Longitude (optional)", form.longitude, KeyboardType.Decimal) {
            form = form.copy(longitude = it)
        }
        FormField("Rules", form.rules, minLines = 3) { form = form.copy(rules = it) }
        FormField("Cancellation policy", form.cancellationPolicy, minLines = 3) {
            form = form.copy(cancellationPolicy = it)
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                form.applyTo(campsite)
                    .onSuccess { error = null; onSave(it) }
                    .onFailure { error = it.message }
            }) { Text("Save") }
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = minLines == 1,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}
======================================================================================= */
