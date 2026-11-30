package com.example.quackapp.View.User

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.platform.testTag
import com.example.quackapp.Controller.DeviceIdGetter
import com.example.quackapp.Controller.UserRepository
import com.example.quackapp.Model.Admin
import com.example.quackapp.Model.User
import androidx.compose.material3.TextButton

import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton

import android.net.Uri

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.ui.draw.clip

import coil.compose.AsyncImage
import com.example.quackapp.View.Admin.AdminScaffold
import com.example.quackapp.View.Entrant.EntrantScaffold

import com.example.quackapp.Controller.UserProfileValidator

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.example.quackapp.View.Owner.OwnerScaffold

/**
 * Shared screen for creating and editing a user profile.
 *
 * During registration, the screen collects personal information and creates a
 * Firestore profile for the selected role. In edit mode, it loads the existing
 * profile and allows the user to update name, email, phone number, and notification
 * preference. Users can also view the app policy and delete their profile.
 *
 * Supports:
 * US 01.07.03 - Update personal information.
 * US 01.08.01 - Delete profile.
 * US 01.10.01 - Opt out of notifications.
 * US 01.11.01 - View app policy and guidelines.
 * US 03.11.01 - Admins see "Switch back to Admin" after switching to an entrant/owner profile.
 *
 * @param navController controls navigation after profile actions.
 * @param selectedRole role assigned when registering a new user.
 * @param isEditing true when editing an existing profile instead of creating one.
 */
@Composable
fun UserProfile(
    navController: NavController,
    selectedRole: String? = null,
    isEditing: Boolean = false
) {

    var name by remember { mutableStateOf("") }

    var email by remember { mutableStateOf("") }

    var phoneNumber by remember { mutableStateOf("") }

    var deviceId by remember { mutableStateOf<String?>(null) }

    var notificationsEnabled by remember { mutableStateOf<Boolean>(true) }

    var userRoles by remember { mutableStateOf<List<String>>(emptyList()) }

    var profileImageUrl by remember { mutableStateOf("") }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    var isRemovingPicture by remember { mutableStateOf(false) }

    var isSaving by remember { mutableStateOf(false) }

    var successMessage by remember { mutableStateOf<String?>(null) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    var policyExpanded by remember { mutableStateOf<Boolean>(false) }

    var nameError by remember { mutableStateOf<String?>(null) }

    var emailError by remember { mutableStateOf<String?>(null) }

    var phoneError by remember { mutableStateOf<String?>(null) }


    LaunchedEffect(Unit) {

        DeviceIdGetter.getDeviceId(

            onSuccess = {
                id -> deviceId = id

                if (isEditing) {

                    UserRepository.getUser(

                        deviceId = id,

                        onResult = { user ->
                            // loading an existing user
                            if (user != null) {
                                name = user.name
                                email = user.email
                                phoneNumber = user.phoneNumber
                                notificationsEnabled = user.notificationsEnabled
                                userRoles = user.roles
                                profileImageUrl = user.profileImageUrl
                            } else {
                                errorMessage = "Unable to find User Profile"
                            }
                        },

                        onFail = {
                            exception -> errorMessage = exception.message ?: "Unable to load User Profile"
                        }

                    )

                }
            },

            onFail = {
                exception -> errorMessage = exception.message ?: "Unable to identify this device"
            }

        )

    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->

        if (uri != null) {
            selectedImageUri = uri
        }

    }


    val content: @Composable (PaddingValues) -> Unit = { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),

            verticalArrangement = Arrangement.spacedBy(12.dp),

            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = if (isEditing) {
                    "My Profile"
                } else {
                    "Create Profile"
                },

                style = MaterialTheme.typography.headlineMedium,

                fontWeight = FontWeight.Bold,

                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = if (isEditing) {
                    "Manage your personal information"
                } else {
                    "Welcome to Quack Camps!"
                },

                style = MaterialTheme.typography.bodyMedium,

                color = MaterialTheme.colorScheme.onSurfaceVariant,

                modifier = Modifier.fillMaxWidth()
            )


            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(
                        color = Color(0xFFCCCCCC)
                    ),

                contentAlignment = Alignment.Center
            ) {

                if (
                    selectedImageUri != null ||
                    profileImageUrl.isNotBlank()
                ) {

                    AsyncImage(
                        model = selectedImageUri ?: profileImageUrl,
                        contentDescription = "User profile picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                } else {

                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Default profile picture",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    imagePicker.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF248AFF),
                )
            ) {
                Text(
                    if (profileImageUrl.isBlank()) {
                        "Add Profile Picture"
                    } else {
                        "Change Profile Picture"
                    }
                )
            }

            if (
                selectedImageUri != null ||
                (isEditing && profileImageUrl.isNotBlank())
            ) {

                TextButton(

                    enabled = !isRemovingPicture,

                    onClick = {

                        errorMessage = null

                        if (selectedImageUri != null) {

                            selectedImageUri = null

                        } else {

                            val id = deviceId

                            if (id != null) {

                                isRemovingPicture = true

                                UserRepository.removeProfilePic(

                                    deviceId = id,

                                    onSuccess = {

                                        profileImageUrl = ""
                                        isRemovingPicture = false
                                    },

                                    onFail = { exception ->

                                        isRemovingPicture = false

                                        errorMessage = exception.message
                                            ?: "Unable to remove profile picture"
                                    }
                                )
                            }
                        }
                    }

                ) {

                    Text(
                        text = when {
                            isRemovingPicture -> "Removing..."
                            selectedImageUri != null -> "Cancel Selection"
                            else -> "Remove Profile Picture"
                        },
                        color = Color.Red
                    )
                }
            }

            // US 03.11.01: an admin using the app as an entrant/owner can go back to admin tools
            if (isEditing && Admin.isAdmin(userRoles)) {
                TextButton(
                    onClick = {
                        navController.navigate("AdminHome") {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                ) {
                    Text("Switch back to Admin", color = Color(0xFF2E7D32))
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text("Name") },
                isError = nameError != null,
                supportingText = { nameError?.let { Text(it) }},
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profileName")
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = null
                },
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                isError = emailError != null,
                supportingText = { emailError?.let {Text(it)}},
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = {
                    phoneNumber = it
                    phoneError = null
                },
                label = { Text("Phone Number") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone
                ),
                isError = phoneError != null,
                supportingText = { phoneError?.let { Text(it) }},
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            Text(
                text = "Preferences",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),

                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Notifications",
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = "Receive lottery and reservation updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = notificationsEnabled,

                    onCheckedChange = {
                        notificationsEnabled = it
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF248AFF),
                        checkedTrackColor = Color.LightGray
                    ),

                    modifier = Modifier.testTag("notificationSwitch")
                )
            }

            errorMessage?.let { message ->

                Text(
                    text = message,
                    color = Color.Red,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),

                enabled = deviceId != null &&
                        !isRemovingPicture &&
                        !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF248AFF)
                ),

                onClick = {

                    errorMessage = null
                    successMessage = null

                    nameError = UserProfileValidator.validateName(name)
                    emailError = UserProfileValidator.validateEmail(email)
                    phoneError = UserProfileValidator.validatePhoneNumber(phoneNumber)

                    if (
                        nameError != null ||
                        emailError != null ||
                        phoneError != null
                    ) {
                        return@Button
                    }

                    val id = deviceId ?: return@Button

                    isSaving = true

                    fun handleError(exception: Exception) {

                        isSaving = false

                        errorMessage = exception.message
                            ?: "Unable to save profile"
                    }

                    fun saveProfile(imageUrl: String) {

                        if (isEditing) {

                            UserRepository.updateUser(
                                deviceId = id,
                                name = name,
                                email = email,
                                phoneNumber = phoneNumber,
                                notificationsEnabled = notificationsEnabled,
                                profileImageUrl = imageUrl,

                                onSuccess = {

                                    profileImageUrl = imageUrl
                                    selectedImageUri = null
                                    isSaving = false
                                    successMessage = "Profile saved successfully"
                                },

                                onFail = { handleError(it) }
                            )

                        } else if (selectedRole != null) {

                            val user = User(
                                deviceId = id,
                                name = name,
                                email = email,
                                phoneNumber = phoneNumber,
                                notificationsEnabled = notificationsEnabled,
                                roles = listOf(selectedRole),
                                profileImageUrl = imageUrl
                            )

                            UserRepository.createUser(
                                user = user,

                                onSuccess = {

                                    isSaving = false

                                    val destination = if (selectedRole == "OWNER") {
                                        "CampsiteOwnerHome/$id"
                                    } else {
                                        "EntrantHome"
                                    }

                                    navController.navigate(destination) {

                                        popUpTo("UserStart") {
                                            inclusive = true
                                        }

                                        launchSingleTop = true
                                    }
                                },

                                onFail = { handleError(it) }
                            )

                        } else {

                            handleError(Exception("No profile role selected"))
                        }
                    }

                    val imageUri = selectedImageUri

                    if (imageUri != null) {

                        UserRepository.uploadProfilePic(
                            deviceId = id,
                            imageUri = imageUri,

                            onSuccess = { downloadUrl ->
                                saveProfile(downloadUrl)
                            },

                            onFail = { handleError(it) }
                        )

                    } else {

                        saveProfile(profileImageUrl)
                    }
                }
            ) {

                Text(
                    text = when {
                        isSaving -> "Saving..."
                        isEditing -> "Save Changes"
                        else -> "Create Profile"
                    }
                )
            }

            successMessage?.let {

                Text(
                    text = it,
                    color = Color(0xFF2E7D32),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(20.dp))

            OutlinedButton(
                onClick = {
                    policyExpanded = !policyExpanded
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (policyExpanded) {
                        "Hide App Policy and Guidelines"
                    } else {
                        "View App Policy and Guidelines"
                    }
                )
            }

            if (policyExpanded) {

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                ) {
                    Text(
                        text = """
                        
                        Thank you for using QuackCamps!
                        1. Be a duck.
                        2. Walk up to the lemonade stand.
                        3. Say to the man, running the stand:
                        4. "Hey! ... got any grapes?"
                        
                    """.trimIndent(),
                        modifier = Modifier
                            .padding(12.dp)
                            .testTag("policyContent")
                    )
                }

            }

            Spacer(Modifier.height(10.dp))


            if (isEditing) {
                Button(
                    onClick = {

                        val id = deviceId

                        if (id != null) {

                            UserRepository.deleteUser(

                                deviceId = id,

                                onSuccess = {
                                    navController.navigate("UserStart") {
                                        popUpTo(navController.graph.startDestinationId) {
                                            inclusive = true
                                        }

                                        launchSingleTop = true

                                    }
                                },

                                onFail = { exception ->
                                    errorMessage =
                                        exception.message ?: "Unable to delete User Profile"
                                }

                            )

                        }

                    },

                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)

                ) {
                    Text("Delete Profile")
                }
            }

        }
    }

    //Gets the right Scaffold for the user editing their profile
    if (isEditing && selectedRole == "ENTRANT") {
        EntrantScaffold(modifier = Modifier, navController) { content(it) }
    } else if (isEditing && selectedRole == "OWNER") {
        OwnerScaffold(navController) { content(it) }
    } else if (isEditing && selectedRole == "ADMIN") {
        AdminScaffold(navController) { content(it) }
    } else {
        Scaffold { content(it) }
    }
}