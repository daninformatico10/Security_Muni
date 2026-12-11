package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.viewmodel.UsuarioViewModel
import kotlinx.coroutines.launch

/**
 * Pantalla de Registro de Usuario conectada desde [LoginScreen].
 *
 * Incluye creación de contraseña propia y confirmación con botón mostrar/ocultar,
 * observando exclusivamente los flujos [StateFlow] expuestos por [UsuarioViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(
    viewModel: UsuarioViewModel = viewModel(factory = UsuarioViewModel.Factory),
    onBackToLogin: () -> Unit = {}
) {
    val form by viewModel.form.collectAsState()
    val errors by viewModel.errors.collectAsState()
    val usuariosRegistrados by viewModel.usuariosRegistrados.collectAsState()
    val usuarioRegistrado by viewModel.ultimoUsuarioRegistrado.collectAsState()

    var mostrarPassword by rememberSaveable { mutableStateOf(false) }
    var mostrarConfirmarPassword by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    usuarioRegistrado?.let { registrado ->
        AlertDialog(
            onDismissRequest = {
                viewModel.consumirConfirmacionRegistro()
                onBackToLogin()
            },
            title = { Text("Confirmación de Registro") },
            text = {
                Text("Te registraste correctamente en Security Muni.\nYa puedes iniciar sesión con tu correo y contraseña.\n\n${registrado.mostrarInfo()}")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.consumirConfirmacionRegistro()
                        onBackToLogin()
                    }
                ) {
                    Text("Ir al Login")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.consumirConfirmacionRegistro() }) {
                    Text("Seguir aquí")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registro de Usuario - Security Muni") },
                navigationIcon = {
                    IconButton(onClick = onBackToLogin) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al Login"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Crear Nueva Cuenta",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = form.nombre,
                        onValueChange = viewModel::onNombreChange,
                        label = { Text("Nombre *") },
                        isError = errors.nombre != null,
                        supportingText = {
                            errors.nombre?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = form.apellido,
                        onValueChange = viewModel::onApellidoChange,
                        label = { Text("Apellido") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = form.nacionalidad,
                            onValueChange = viewModel::onNacionalidadChange,
                            label = { Text("Nacionalidad") },
                            placeholder = { Text("Chilena") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = form.edad?.toString() ?: "",
                            onValueChange = { viewModel.onEdadChange(it.toIntOrNull()) },
                            label = { Text("Edad (18-99) *") },
                            isError = errors.edad != null,
                            supportingText = {
                                errors.edad?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = form.telefono,
                        onValueChange = viewModel::onTelefonoChange,
                        label = { Text("Teléfono") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = form.correo,
                        onValueChange = viewModel::onCorreoChange,
                        label = { Text("Correo Electrónico *") },
                        isError = errors.correo != null,
                        supportingText = {
                            errors.correo?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = form.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = { Text("Contraseña (mín. 6 caracteres) *") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Contraseña"
                            )
                        },
                        trailingIcon = {
                            TextButton(onClick = { mostrarPassword = !mostrarPassword }) {
                                Text(if (mostrarPassword) "Ocultar" else "Mostrar")
                            }
                        },
                        visualTransformation = if (mostrarPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        isError = errors.password != null,
                        supportingText = {
                            errors.password?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = form.confirmarPassword,
                        onValueChange = viewModel::onConfirmarPasswordChange,
                        label = { Text("Confirmar Contraseña *") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Confirmar contraseña"
                            )
                        },
                        trailingIcon = {
                            TextButton(onClick = { mostrarConfirmarPassword = !mostrarConfirmarPassword }) {
                                Text(if (mostrarConfirmarPassword) "Ocultar" else "Mostrar")
                            }
                        },
                        visualTransformation = if (mostrarConfirmarPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        isError = errors.confirmarPassword != null,
                        supportingText = {
                            errors.confirmarPassword?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = form.aceptaTerminos,
                            onCheckedChange = viewModel::onAceptaTerminosChange
                        )
                        Text("Acepto los términos y condiciones *")
                    }
                    errors.terminos?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = form.quiereNotificaciones,
                            onCheckedChange = viewModel::onQuiereNotificacionesChange
                        )
                        Text("¿Quieres recibir notificaciones comunales?")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            if (!viewModel.guardarUsuario()) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Corrige los errores antes de enviar")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Guardar y Registrar Usuario", fontWeight = FontWeight.Bold)
                    }

                    TextButton(
                        onClick = onBackToLogin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("¿Ya tienes cuenta? Inicia sesión aquí")
                    }
                }
            }

            if (usuariosRegistrados.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Usuarios Registrados (${usuariosRegistrados.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider()
                        usuariosRegistrados.forEach { usuario ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${usuario.nombre} ${usuario.apellido}".trim(),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = usuario.correo,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
