package com.hergo.backend.exception;

/** Levée quand un utilisateur authentifié agit sur une ressource qui ne lui appartient pas. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
