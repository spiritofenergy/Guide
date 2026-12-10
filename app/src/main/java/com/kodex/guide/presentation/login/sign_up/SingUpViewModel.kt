package com.kodex.guide.presentation.login.sign_up

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kodex.guide.data.model.PersonalDataDTO
import com.kodex.guide.data.source.local.PreferenceDataSource
import com.kodex.guide.data.source.remote.FirebaseUserSettingsDataSource
import com.kodex.guide.domain.model.User
import com.kodex.guide.domain.repository.AuthRepo
import com.kodex.guide.presentation.navigation.NavRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import com.kodex.guide.domain.usecase.isValidRussianPhoneNumber


@HiltViewModel
class SingUpViewModel @Inject constructor(
    private val authRepo : AuthRepo,
    private val firebaseUserSettingsDataSource: FirebaseUserSettingsDataSource,
    private val preferenceDataSource: PreferenceDataSource
) : ViewModel() {
    val currentUser = mutableStateOf<User?>(null)
    val validationErrors = mutableStateOf<List<String>>(emptyList()) // 👈 Добавьте это

   // val errorState = mutableStateOf("")
    val successState = mutableStateOf(false)
    val emailState = mutableStateOf("")
    val passwordState = mutableStateOf("")
    val nameState = mutableStateOf("")
    val phoneState = mutableStateOf("")

    fun signUp(
        onSignUpSuccess: (NavRoutes.HomeDataObject) -> Unit
    ) = viewModelScope.launch {

            // 1. Собираем ВСЕ ошибки в один список
            val errors = mutableListOf<String>()

            if (nameState.value.isBlank()) errors.add("Введите имя")
            if (emailState.value.isBlank()) errors.add("Введите логин (email)")
            if (passwordState.value.isBlank()) errors.add("Введите пароль")
            else if (passwordState.value.length < 6) errors.add("Пароль должен быть не менее 6 символов")

            if (phoneState.value.isBlank()) {
                errors.add("Введите номер телефона")
            } else if (!isValidRussianPhoneNumber(phoneState.value)) {
                errors.add("Введите корректный номер телефона: 10 цифр или +7/8 и 10 цифр")
            }

            // 2. Если есть ошибки — показываем диалог и останавливаемся
            if (errors.isNotEmpty()) {
                validationErrors.value = errors
                return@launch
            }

            // 3. Если ошибок нет — очищаем список и идем в Firebase
            validationErrors.value = emptyList()

            val authResult = authRepo.signUp(emailState.value, passwordState.value)

            authResult.fold(
                onSuccess = { user ->
                    val userWithName = user.copy(userName = nameState.value)
                    authRepo.createUserProfile(userWithName)

                    val insertResult = firebaseUserSettingsDataSource.insertPersonalData(
                        personalData = PersonalDataDTO(nameState.value, phoneState.value)
                    )

                    insertResult.fold(
                        onSuccess = {
                            onSignUpSuccess(NavRoutes.HomeDataObject(user.uid, user.email))
                        },
                        onFailure = { exception ->
                            // Ошибку из Firebase тоже показываем в диалоге
                            validationErrors.value = listOf("Ошибка сохранения: ${exception.message}")
                            Log.e("SignUp", "Не удалось сохранить данные", exception)
                        }
                    )
                },
                onFailure = { exception ->
                    // Ошибку авторизации тоже показываем в диалоге
                    validationErrors.value = listOf(exception.message ?: "Unknown error")
                }
            )
        }

    fun saveLastName(){
        preferenceDataSource.saveName(PreferenceDataSource.NAME_KEY, nameState.value)
    }
    fun saveLastPhone(){
        preferenceDataSource.savePhone(PreferenceDataSource.PHONE_KEY, phoneState.value)
    }
    fun saveLastEmail(){
        preferenceDataSource.saveEmail(PreferenceDataSource.EMAIL_KEY, emailState.value)
    }
    fun saveLastPassword(){
        preferenceDataSource.savePassword(PreferenceDataSource.PASSWORD_KEY, passwordState.value)
    }


    fun getName() {
        nameState.value = preferenceDataSource.getName(PreferenceDataSource.NAME_KEY, "")
    }
    fun getPhone() {
        phoneState.value = preferenceDataSource.getPhone(PreferenceDataSource.PHONE_KEY, "")
    }
    fun getEmail() {
        emailState.value = preferenceDataSource.getEmail(PreferenceDataSource.EMAIL_KEY, "")
    }
    fun getPassword() {
        passwordState.value = preferenceDataSource.getPassword(PreferenceDataSource.PASSWORD_KEY, "")
    }



        fun getAccountState(){
        currentUser.value = authRepo.getCurrentUser()
    }
}