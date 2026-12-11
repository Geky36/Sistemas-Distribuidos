public enum TipoFallaBizantina {
    /** Nodo leal: envía el mismo voto a todos y reporta ecos verídicos. */
    NINGUNA,
    /** Nodo bizantino (Parte 3): envía SI a nodos pares y NO a nodos impares. */
    EQUIVOCACION_VOTO,
    /** Coordinador bizantino: emite decisiones contradictorias a los pares. */
    COORDINADOR_MALICIOSO,
    /** Nodo bizantino que inyecta payloads corruptos/inválidos. */
    MENSAJE_CORRUPTO
}