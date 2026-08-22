package io.github.mgluizbrito.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ModelTest {

    @Test
    void testUserRecordDefaults() {
        User userDefault = new User("12345678900", "usuario", "senha123");
        assertEquals("DLG", userDefault.domain());
        assertEquals("12345678900", userDefault.cpf());
        assertEquals("usuario", userDefault.username());
        assertEquals("senha123", userDefault.password());

        User customUser = new User("XYZ", "12345678900", "usuario", "senha123");
        assertEquals("XYZ", customUser.domain());
    }

    @Test
    void testCtrcResultFactories() {
        Ctrc ctrc = new Ctrc("038123456", "038", "123456", "REMETENTE TESTE", "AMAZON", "AMAZON", "AMAZON", "SAO PAULO");

        CtrcResult okResult = CtrcResult.success(ctrc, "Baixa Efetuada");
        assertEquals(CtrcStatus.BAIXADO, okResult.status());
        assertEquals("Baixa Efetuada", okResult.message());

        CtrcResult errResult = CtrcResult.error(ctrc, "Documento invalido");
        assertEquals(CtrcStatus.ERRO, errResult.status());
        assertEquals("Documento invalido", errResult.message());

        CtrcResult cancelResult = CtrcResult.cancelled(ctrc);
        assertEquals(CtrcStatus.CANCELADO, cancelResult.status());
    }
}
