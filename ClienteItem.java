package com.lambda.dynamodb;

public class ClienteItem {
    private String id;
    private String nombre_apellido;
    private String direccion;
    private String gmail;
    private String telefono;
    private String estado_civil;

    public ClienteItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNombre_apellido() { return nombre_apellido; }
    public void setNombre_apellido(String nombre_apellido) { this.nombre_apellido = nombre_apellido; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getGmail() { return gmail; }
    public void setGmail(String gmail) { this.gmail = gmail; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getEstado_civil() { return estado_civil; }
    public void setEstado_civil(String estado_civil) { this.estado_civil = estado_civil; }
}
