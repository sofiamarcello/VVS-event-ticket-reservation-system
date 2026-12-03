package com.ticketsystem.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ticketsystem.model.User;

import java.sql.SQLException;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Integracion funcional (caja negra): UserService + UserRepository + User reales
 * sobre H2. Registro, inicio de sesion y cambio de contrasena. Un solo assert por prueba.
 */
class UserServiceIntegrationTest {

    private static final String USERNAME = "ana";
    private static final String PASSWORD = "secret";
    private static final String NEW_PASSWORD = "newpass";

    private DatabaseFixture db;
    private User user;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DatabaseFixture();
        user = db.userService.registerUser(USERNAME, PASSWORD, "USER");
    }

    @AfterEach
    void tearDown() throws SQLException {
        db.close();
    }

    // ---- Registro ----

    @ParameterizedTest
    @ValueSource(strings = {"USER", "ADMIN"})
    void rolSeConservaAlRegistrar(String role) {
        User registered = db.userService.registerUser("otro", PASSWORD, role);
        assertEquals(role, db.userService.getUserById(registered.getUserId()).getRole());
    }

    @Test
    void usuarioRegistradoSePuedeRecuperarPorId() {
        assertEquals(USERNAME, db.userService.getUserById(user.getUserId()).getUsername());
    }

    @Test
    void usuarioRegistradoSePuedeBuscarPorNombre() {
        assertTrue(db.userService.getUserByUsername(USERNAME).isPresent());
    }

    @Test
    void registrarNombreDuplicadoSeRechaza() {
        assertThrows(IllegalArgumentException.class,
                () -> db.userService.registerUser(USERNAME, "otra", "USER"));
    }

    @Test
    void usuarioInexistenteDevuelveNull() {
        assertNull(db.userService.getUserById(UUID.randomUUID()));
    }

    // Usuarios adicionales al registrado en setUp: ninguno, uno y varios
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3})
    void getAllUsersDevuelveTodosLosUsuariosRegistrados(int extraUsers) {
        for (int i = 0; i < extraUsers; i++) {
            db.userService.registerUser("usuario" + i, PASSWORD, "USER");
        }
        assertEquals(extraUsers + 1, db.userService.getAllUsers().size());
    }

    // ---- Inicio de sesion ----

    @Test
    void loginConContrasenaCorrectaDevuelveElUsuario() {
        assertEquals(user.getUserId(),
                db.userService.login(USERNAME, PASSWORD).orElseThrow().getUserId());
    }

    // Contrasenas invalidas: nula, vacia, distinta, mayusculas y con espacio inicial
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"wrong", "SECRET", " secret"})
    void loginConContrasenaIncorrectaSeRechaza(String password) {
        assertTrue(db.userService.login(USERNAME, password).isEmpty());
    }

    @Test
    void loginConUsuarioInexistenteSeRechaza() {
        assertTrue(db.userService.login("nadie", PASSWORD).isEmpty());
    }

    // ---- Cambio de contrasena ----

    @Test
    void cambiarContrasenaConLaActualDevuelveTrue() {
        assertTrue(db.userService.updatePassword(user.getUserId(), PASSWORD, NEW_PASSWORD));
    }

    @ParameterizedTest
    @ValueSource(strings = {"wrong", "SECRET"})
    void cambiarContrasenaConActualIncorrectaDevuelveFalse(String oldPassword) {
        assertFalse(db.userService.updatePassword(user.getUserId(), oldPassword, NEW_PASSWORD));
    }

    @Test
    void cambiarContrasenaDeUsuarioInexistenteDevuelveFalse() {
        assertFalse(db.userService.updatePassword(UUID.randomUUID(), PASSWORD, NEW_PASSWORD));
    }

    @Tag("known-bug")
    @Test
    void laNuevaContrasenaPermiteIniciarSesion() {
        db.userService.updatePassword(user.getUserId(), PASSWORD, NEW_PASSWORD);
        assertTrue(db.userService.login(USERNAME, NEW_PASSWORD).isPresent());
    }

    @Tag("known-bug")
    @Test
    void laContrasenaAntiguaYaNoPermiteIniciarSesion() {
        db.userService.updatePassword(user.getUserId(), PASSWORD, NEW_PASSWORD);
        assertTrue(db.userService.login(USERNAME, PASSWORD).isEmpty());
    }
}