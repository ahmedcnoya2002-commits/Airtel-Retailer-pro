package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Transgender
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.CustomerGender
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.StatusTag
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val registrationDistricts = listOf(
    "Lilongwe",
    "Blantyre",
    "Mzuzu",
    "Zomba",
    "Kasungu",
    "Mangochi",
    "Salima",
    "Dedza",
)

private val phoneAllowedRegex = Regex("^\\+?[0-9\\s\\-]{7,25}$")
private val dobFormatRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerRegistrationScreen(
    agentName: String,
    agentCode: String,
    onBack: () -> Unit,
    onSubmit: (
        fullName: String,
        phone: String,
        nationalId: String,
        dateOfBirth: String,
        gender: CustomerGender,
        address: String,
        district: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val semantic = LocalSemanticColors.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("+265") }
    var nationalId by rememberSaveable { mutableStateOf("") }
    var dateOfBirth by rememberSaveable { mutableStateOf("") }
    var genderName by rememberSaveable { mutableStateOf(CustomerGender.FEMALE.name) }
    var district by rememberSaveable { mutableStateOf(registrationDistricts.first()) }
    var address by rememberSaveable { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var attemptedSubmit by rememberSaveable { mutableStateOf(false) }

    val selectedGender = remember(genderName) {
        CustomerGender.entries.firstOrNull { it.name == genderName } ?: CustomerGender.FEMALE
    }

    val fullNameError by remember(fullName) {
        derivedStateOf {
            val trimmed = fullName.trim()
            when {
                trimmed.isEmpty() -> "Full name is required"
                trimmed.length < 2 -> "Enter at least 2 characters"
                trimmed.length > 100 -> "Must be 100 characters or fewer"
                else -> null
            }
        }
    }

    val phoneError by remember(phone) {
        derivedStateOf {
            val trimmed = phone.trim()
            val digits = trimmed.count { it.isDigit() }
            when {
                trimmed.isEmpty() -> "Phone number is required"
                !phoneAllowedRegex.matches(trimmed) || digits < 7 -> "Enter a valid number (e.g. +265991234567)"
                trimmed.length > 25 -> "Must be 25 characters or fewer"
                else -> null
            }
        }
    }

    val nationalIdError by remember(nationalId) {
        derivedStateOf {
            val trimmed = nationalId.trim()
            when {
                trimmed.isEmpty() -> "National ID number is required"
                trimmed.length < 4 -> "Enter at least 4 characters"
                trimmed.length > 32 -> "Must be 32 characters or fewer"
                else -> null
            }
        }
    }

    val dobError by remember(dateOfBirth) {
        derivedStateOf {
            val trimmed = dateOfBirth.trim()
            when {
                trimmed.isEmpty() -> "Date of birth is required"
                !dobFormatRegex.matches(trimmed) -> "Use YYYY-MM-DD or tap the calendar"
                computeAgeYears(trimmed) == null -> "Enter a valid past date"
                else -> null
            }
        }
    }

    val addressError by remember(address) {
        derivedStateOf {
            val trimmed = address.trim()
            when {
                trimmed.isEmpty() -> "Residential address is required"
                trimmed.length < 2 -> "Enter at least 2 characters"
                trimmed.length > 200 -> "Must be 200 characters or fewer"
                else -> null
            }
        }
    }

    val ageLabel = remember(dateOfBirth) {
        computeAgeYears(dateOfBirth.trim())?.let { "$it yrs" }
    }

    val completedSteps by remember(fullNameError, phoneError, nationalIdError, dobError, addressError) {
        derivedStateOf {
            listOf(fullNameError, phoneError, nationalIdError, dobError, addressError).count { it == null }
        }
    }

    val isFormValid = completedSteps == 5

    fun resetForm() {
        fullName = ""
        phone = "+265"
        nationalId = ""
        dateOfBirth = ""
        genderName = CustomerGender.FEMALE.name
        district = registrationDistricts.first()
        address = ""
        attemptedSubmit = false
    }

    fun handleSubmit() {
        attemptedSubmit = true
        if (!isFormValid) return
        focusManager.clearFocus()
        onSubmit(
            fullName.trim(),
            phone.trim(),
            nationalId.trim().uppercase(Locale.US),
            dateOfBirth.trim(),
            selectedGender,
            address.trim(),
            district,
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("customer_registration_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("cust_reg_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.reg_screen_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.reg_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = ::resetForm,
                        modifier = Modifier.testTag("cust_reg_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.cd_reset_form),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.cardBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding(),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("cust_reg_cancel_button"),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = ::handleSubmit,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("cust_reg_submit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.reg_submit_cta),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header progress banner
                RegistrationProgressBanner(
                    completedFields = completedSteps,
                    totalFields = 5,
                    agentCode = agentCode,
                )

                // Demo disclaimer banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.warningContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = semantic.warning,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.reg_demo_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Section 1: Personal Identity
                ExecutiveCard(contentPadding = 16.dp) {
                    FormSectionHeader(
                        step = "01",
                        title = "Personal Details",
                        subtitle = "Subscriber full legal name, gender, and birth date",
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (it.length <= 100) fullName = it },
                        label = { Text("Full Name *") },
                        placeholder = { Text("e.g. Chifundo Banda") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        isError = attemptedSubmit && fullNameError != null,
                        supportingText = if (attemptedSubmit && fullNameError != null) {
                            { Text(fullNameError.orEmpty()) }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cust_reg_name_input"),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Date of Birth *",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (ageLabel != null) {
                            StatusTag(
                                label = ageLabel,
                                backgroundColor = semantic.positiveContainer,
                                contentColor = semantic.positive,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = dateOfBirth,
                            onValueChange = { if (it.length <= 10) dateOfBirth = it },
                            label = { Text("YYYY-MM-DD") },
                            placeholder = { Text("1996-04-18") },
                            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier.testTag("cust_reg_dob_picker_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = stringResource(R.string.cd_pick_date),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                            isError = attemptedSubmit && dobError != null,
                            supportingText = {
                                if (attemptedSubmit && dobError != null) {
                                    Text(dobError.orEmpty())
                                } else {
                                    Text("Tap calendar icon or type YYYY-MM-DD")
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cust_reg_dob_input"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Gender *",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CustomerGender.entries.forEach { g ->
                            val selected = g == selectedGender
                            val gIcon = when (g) {
                                CustomerGender.MALE -> Icons.Rounded.Male
                                CustomerGender.FEMALE -> Icons.Rounded.Female
                                CustomerGender.OTHER -> Icons.Rounded.Transgender
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else semantic.cardBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { genderName = g.name }
                                    .testTag("cust_reg_gender_${g.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = gIcon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = g.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Contact & National ID
                ExecutiveCard(contentPadding = 16.dp) {
                    FormSectionHeader(
                        step = "02",
                        title = "Contact & Identification",
                        subtitle = "Active mobile number and national ID document reference",
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                            if (filtered.length <= 25) phone = filtered
                        },
                        label = { Text("Phone Number *") },
                        placeholder = { Text("+265991234567") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                        isError = attemptedSubmit && phoneError != null,
                        supportingText = {
                            if (attemptedSubmit && phoneError != null) {
                                Text(phoneError.orEmpty())
                            } else {
                                Text("Include Malawi country code (+265)")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cust_reg_phone_input"),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = nationalId,
                        onValueChange = { if (it.length <= 32) nationalId = it.uppercase(Locale.US) },
                        label = { Text("National ID Number *") },
                        placeholder = { Text("e.g. MW-DEMO-104928") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                        isError = attemptedSubmit && nationalIdError != null,
                        supportingText = {
                            if (attemptedSubmit && nationalIdError != null) {
                                Text(nationalIdError.orEmpty())
                            } else {
                                Text("Enter demo ID reference (4–32 characters)")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cust_reg_nid_input"),
                    )
                }

                // Section 3: Address & District
                ExecutiveCard(contentPadding = 16.dp) {
                    FormSectionHeader(
                        step = "03",
                        title = "Residential Address",
                        subtitle = "Select district and enter street, area, or village",
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "District *",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        registrationDistricts.forEach { dist ->
                            FilterChip(
                                selected = dist == district,
                                onClick = { district = dist },
                                label = { Text(dist) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.testTag("cust_reg_district_${dist.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = address,
                        onValueChange = { if (it.length <= 200) address = it },
                        label = { Text("Physical Address *") },
                        placeholder = { Text("Area, Plot / House No., Street or TA") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        isError = attemptedSubmit && addressError != null,
                        supportingText = {
                            if (attemptedSubmit && addressError != null) {
                                Text(addressError.orEmpty())
                            } else {
                                Text("${address.length}/200 characters")
                            }
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cust_reg_address_input"),
                    )
                }

                // Commission & attribution preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = semantic.positiveContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, semantic.positive.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.positive,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Agent: $agentName",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Code: $agentCode · Recorded as Verified (Demo)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        StatusTag(
                            label = "+MWK 350",
                            backgroundColor = semantic.positive,
                            contentColor = Color.White,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dateOfBirth) {
            parseDateToUtcMillis(dateOfBirth.trim()) ?: defaultDobMillis()
        }
        val todayMillis = remember { System.currentTimeMillis() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            yearRange = 1920..Calendar.getInstance().get(Calendar.YEAR),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayMillis
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateOfBirth = formatUtcMillisToIso(millis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("cust_reg_dob_confirm"),
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun RegistrationProgressBanner(
    completedFields: Int,
    totalFields: Int,
    agentCode: String,
) {
    val progress = (completedFields.toFloat() / totalFields.toFloat()).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF9E001A), Color(0xFFD90429))
                )
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SUBSCRIBER KYC FORM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Text(
                        text = "$completedFields of $totalFields required fields ready",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = agentCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.25f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun FormSectionHeader(
    step: String,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatUtcMillisToIso(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(millis))
}

private fun parseDateToUtcMillis(isoDate: String): Long? {
    if (!dobFormatRegex.matches(isoDate)) return null
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(isoDate)?.time
    }.getOrNull()
}

private fun defaultDobMillis(): Long {
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(1996, Calendar.JUNE, 15, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun computeAgeYears(isoDate: String): Int? {
    val millis = parseDateToUtcMillis(isoDate) ?: return null
    val now = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    val dob = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
    if (dob.after(now)) return null
    var age = now.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
    if (now.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) {
        age -= 1
    }
    return if (age in 0..130) age else null
}
