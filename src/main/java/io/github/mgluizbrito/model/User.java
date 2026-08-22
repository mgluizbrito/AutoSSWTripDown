package io.github.mgluizbrito.model;

public record User(String domain, String cpf, String username, String password) {
    public User(String cpf, String username, String password) {
        this("DLG", cpf, username, password);
    }
}

