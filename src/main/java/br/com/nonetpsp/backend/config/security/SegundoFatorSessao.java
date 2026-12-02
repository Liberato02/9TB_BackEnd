package br.com.nonetpsp.backend.config.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public final class SegundoFatorSessao {

    public static final String COOKIE_COMPUTADOR = "ARIA_COMPUTADOR";
    public static final String CONFIRMADO = "segundoFatorConfirmado";
    public static final String SEGREDO_PENDENTE = "segredoAutenticadorPendente";
    public static final String TENTATIVAS = "tentativasSegundoFator";

    private SegundoFatorSessao() {
    }

    public static boolean confirmado(HttpServletRequest request, String identificador) {
        HttpSession sessao = request.getSession(false);

        if (sessao == null) {
            return false;
        }

        try {
            return Long.valueOf(identificador).equals(sessao.getAttribute(CONFIRMADO));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static void recomecar(HttpSession sessao) {
        sessao.removeAttribute(CONFIRMADO);
        sessao.removeAttribute(SEGREDO_PENDENTE);
        sessao.removeAttribute(TENTATIVAS);
    }

    public static String tokenDoComputador(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (COOKIE_COMPUTADOR.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }
}
