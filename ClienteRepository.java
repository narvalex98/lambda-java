package com.lambda.dynamodb;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.Map;

public class ClienteRepository {
    private final DynamoDbClient client;
    private final String tableName;

    public ClienteRepository(String tableName) {
        this.client = DynamoClient.getClient();
        this.tableName = tableName;
    }

    public void putCliente(ClienteItem c) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("id", AttributeValue.builder().s(c.getId()).build());
        item.put("nombre_apellido", AttributeValue.builder().s(c.getNombre_apellido()).build());
        item.put("direccion", AttributeValue.builder().s(c.getDireccion()).build());
        item.put("gmail", AttributeValue.builder().s(c.getGmail()).build());
        item.put("telefono", AttributeValue.builder().s(c.getTelefono()).build());
        item.put("estado_civil", AttributeValue.builder().s(c.getEstado_civil()).build());

        client.putItem(PutItemRequest.builder()
                .tableName(tableName)
                .item(item)
                .build());
    }

    public Optional<ClienteItem> getCliente(String id) {
        Map<String, AttributeValue> key = Map.of("id", AttributeValue.builder().s(id).build());
        GetItemResponse resp = client.getItem(GetItemRequest.builder().tableName(tableName).key(key).build());
        if (resp.hasItem()) {
            return Optional.of(mapToCliente(resp.item()));
        }
        return Optional.empty();
    }
    // Actualizar solo los campos que vengan en el mapa "updates"
public void updateCliente(String id, Map<String, String> updates) {
    if (updates == null || updates.isEmpty()) return;

    Map<String, AttributeValue> key = Map.of("id", AttributeValue.builder().s(id).build());

    // Construir expresión de update como: "SET campo1 = :v1, campo2 = :v2"
    StringBuilder updateExpr = new StringBuilder();
    Map<String, AttributeValue> exprAttrValues = new HashMap<>();

    int i = 0;
    for (Map.Entry<String, String> e : updates.entrySet()) {
        String attr = e.getKey();
        String val = e.getValue() == null ? "" : e.getValue();

        String placeholder = ":v" + i;
        if (i > 0) updateExpr.append(", ");
        updateExpr.append(attr).append(" = ").append(placeholder);
        exprAttrValues.put(placeholder, AttributeValue.builder().s(val).build());
        i++;
    }

    UpdateItemRequest req = UpdateItemRequest.builder()
            .tableName(tableName)
            .key(key)
            .updateExpression("SET " + updateExpr.toString())
            .expressionAttributeValues(exprAttrValues)
            .build();

    client.updateItem(req);
}


    public boolean deleteCliente(String id) {
        Map<String, AttributeValue> key = Map.of("id", AttributeValue.builder().s(id).build());
        client.deleteItem(DeleteItemRequest.builder().tableName(tableName).key(key).build());
        return true;
    }

    public List<ClienteItem> listClientes() {
        ScanResponse resp = client.scan(ScanRequest.builder().tableName(tableName).build());
        return resp.items().stream().map(this::mapToCliente).collect(Collectors.toList());
    }

    private ClienteItem mapToCliente(Map<String, AttributeValue> item) {
        ClienteItem c = new ClienteItem();
        c.setId(item.get("id").s());
        c.setNombre_apellido(item.getOrDefault("nombre_apellido", AttributeValue.builder().s("").build()).s());
        c.setDireccion(item.getOrDefault("direccion", AttributeValue.builder().s("").build()).s());
        c.setGmail(item.getOrDefault("gmail", AttributeValue.builder().s("").build()).s());
        c.setTelefono(item.getOrDefault("telefono", AttributeValue.builder().s("").build()).s());
        c.setEstado_civil(item.getOrDefault("estado_civil", AttributeValue.builder().s("").build()).s());
        return c;
    }
}
