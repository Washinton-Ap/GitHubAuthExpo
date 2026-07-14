package com.example.githubauthdemo;

/** Modelo que representa un repositorio de GitHub. */
public class Repositorio {

    private final String nombre;
    private final String nombreCompleto;   // usuario/repositorio
    private final String descripcion;
    private final String lenguaje;
    private final boolean privado;
    private final int estrellas;
    private final String urlWeb;

    public Repositorio(String nombre, String nombreCompleto, String descripcion,
                       String lenguaje, boolean privado, int estrellas, String urlWeb) {
        this.nombre = nombre;
        this.nombreCompleto = nombreCompleto;
        this.descripcion = descripcion;
        this.lenguaje = lenguaje;
        this.privado = privado;
        this.estrellas = estrellas;
        this.urlWeb = urlWeb;
    }

    public String getNombre()         { return nombre; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getDescripcion()    { return descripcion; }
    public String getLenguaje()       { return lenguaje; }
    public boolean esPrivado()        { return privado; }
    public int getEstrellas()         { return estrellas; }
    public String getUrlWeb()         { return urlWeb; }
}
