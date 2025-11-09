package com.lambda.dynamodb;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.google.gson.Gson;

import java.lang.reflect.Type;
import java.util.*;

public class LambdaHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {
    private static final Gson gson = new Gson();
    private final String tableName = System.getenv().getOrDefault("TABLE_NAME", "Clientes");
    private final ClienteRepository repo = new ClienteRepository(tableName);

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
        context.getLogger().log("Evento recibido: " + gson.toJson(event) + "\n");

        Map<String, Object> response = new HashMap<>();
        try {
            // ------------- Detectar método HTTP (soporta HTTP API v2 y REST v1) -------------
            String method = null;
            if (event.containsKey("httpMethod") && event.get("httpMethod") != null) {
                method = String.valueOf(event.get("httpMethod"));
            } else {
                // Intentar extraer requestContext.http.method (HTTP API v2)
                try {
                    Object rc = event.get("requestContext");
                    if (rc instanceof Map) {
                        Object http = ((Map) rc).get("http");
                        if (http instanceof Map) {
                            Object methodObj = ((Map) http).get("method");
                            if (methodObj != null) method = methodObj.toString();
                        }
                    }
                } catch (Exception ignore) {}
            }

            // ------------- Si HTTP (viene desde API Gateway) -------------
            if (method != null) {
                method = method.toUpperCase(Locale.ROOT);

                // preparar headers de respuesta
                Map<String, String> headers = new HashMap<>();
                headers.put("Content-Type", "application/json");

                switch (method) {
                    case "POST": {
                        // body puede venir como String o ya como Map
                        String bodyStr = null;
                        if (event.get("body") instanceof String) {
                            bodyStr = (String) event.get("body");
                        } else if (event.get("body") != null) {
                            bodyStr = gson.toJson(event.get("body"));
                        }

                        if (bodyStr == null || bodyStr.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "Body requerido")));
                            response.put("headers", headers);
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }

                        
                        TipoCliente t = new TipoCliente();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> bodyMap = gson.fromJson(bodyStr, Map.class);
                        ClienteItem cliente = gson.fromJson(gson.toJson(bodyMap), ClienteItem.class);

                        if (cliente.getId() == null || cliente.getId().isBlank()) {
                            cliente.setId(UUID.randomUUID().toString());
                        }
                        repo.putCliente(cliente);

                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(cliente));
                        response.put("headers", headers);
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }

                    case "GET": {
                        
                        Map<String, String> query = null;
                        if (event.get("queryStringParameters") instanceof Map) {
                            query = (Map<String, String>) event.get("queryStringParameters");
                        }
                     
                        Map<String, String> pathParams = null;
                        if (event.get("pathParameters") instanceof Map) {
                            pathParams = (Map<String, String>) event.get("pathParameters");
                        }

                        if ((pathParams != null && pathParams.containsKey("id") && pathParams.get("id") != null) ||
                            (query != null && query.containsKey("id") && query.get("id") != null)) {

                            String id = pathParams != null && pathParams.containsKey("id") ? pathParams.get("id") : query.get("id");
                            Optional<ClienteItem> oc = repo.getCliente(id);
                            if (oc.isPresent()) {
                                response.put("statusCode", 200);
                                response.put("body", gson.toJson(oc.get()));
                            } else {
                                response.put("statusCode", 404);
                                response.put("body", gson.toJson(Map.of("message", "No encontrado")));
                            }
                        } else {
                            List<ClienteItem> lista = repo.listClientes();
                            response.put("statusCode", 200);
                            response.put("body", gson.toJson(lista));
                        }

                        Map<String, String> headersGet = new HashMap<>();
                        headersGet.put("Content-Type", "application/json");
                        response.put("headers", headersGet);
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }

                    case "DELETE": {
                        Map<String, String> queryDel = null;
                        if (event.get("queryStringParameters") instanceof Map) {
                            queryDel = (Map<String, String>) event.get("queryStringParameters");
                        }
                        Map<String, String> pathParams = null;
                        if (event.get("pathParameters") instanceof Map) {
                            pathParams = (Map<String, String>) event.get("pathParameters");
                        }

                        String id = null;
                        if (pathParams != null && pathParams.containsKey("id")) id = pathParams.get("id");
                        else if (queryDel != null && queryDel.containsKey("id")) id = queryDel.get("id");

                        if (id == null || id.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "Se requiere id para eliminar")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }

                        repo.deleteCliente(id);
                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(Map.of("message", "Eliminado correctamente")));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }

                    case "PUT":
                    case "PATCH": {
                        
                        String bodyStr = null;
                        if (event.get("body") instanceof String) {
                            bodyStr = (String) event.get("body");
                        } else if (event.get("body") != null) {
                            bodyStr = gson.toJson(event.get("body"));
                        }

                        Map<String, String> pathParams = null;
                        if (event.get("pathParameters") instanceof Map) {
                            pathParams = (Map<String, String>) event.get("pathParameters");
                        }
                        Map<String, String> queryPut = null;
                        if (event.get("queryStringParameters") instanceof Map) {
                            queryPut = (Map<String, String>) event.get("queryStringParameters");
                        }

                        String id = pathParams != null && pathParams.containsKey("id") ? pathParams.get("id") :
                                    (queryPut != null ? queryPut.get("id") : null);

                        if (id == null || id.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "id requerido para update")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }

                        if (bodyStr == null || bodyStr.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "body con campos a actualizar requerido")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }

                        @SuppressWarnings("unchecked")
                        Map<String, Object> bodyMap = gson.fromJson(bodyStr, Map.class);
                        Map<String, String> updates = new HashMap<>();
                        for (Object k : bodyMap.keySet()) {
                            String key = k.toString();
                            Object v = bodyMap.get(key);
                            updates.put(key, v == null ? "" : v.toString());
                        }

                        repo.updateCliente(id, updates);
                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(Map.of("message", "Cliente actualizado correctamente")));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }

                    default: {
                        response.put("statusCode", 400);
                        response.put("body", gson.toJson(Map.of("error", "Método HTTP no soportado: " + method)));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                }
            }

           
            if (event.containsKey("operation")) {
                String operation = String.valueOf(event.get("operation")).toLowerCase(Locale.ROOT);
                switch (operation) {
                    case "create": {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> body = (Map<String, Object>) event.get("body");
                        ClienteItem cliente = gson.fromJson(gson.toJson(body), ClienteItem.class);
                        if (cliente.getId() == null || cliente.getId().isBlank()) {
                            cliente.setId(UUID.randomUUID().toString());
                        }
                        repo.putCliente(cliente);
                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(cliente));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                    case "get": {
                        String id = (String) event.get("id");
                        if (id == null || id.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "id requerido")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }
                        Optional<ClienteItem> oc = repo.getCliente(id);
                        if (oc.isPresent()) {
                            response.put("statusCode", 200);
                            response.put("body", gson.toJson(oc.get()));
                        } else {
                            response.put("statusCode", 404);
                            response.put("body", gson.toJson(Map.of("message", "No encontrado")));
                        }
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                    case "list": {
                        List<ClienteItem> lista = repo.listClientes();
                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(lista));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                    case "delete": {
                        String id = (String) event.get("id");
                        if (id == null || id.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "id requerido")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }
                        repo.deleteCliente(id);
                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(Map.of("message", "Eliminado")));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                    case "update": {
                        String id = (String) event.get("id");
                        if (id == null || id.isBlank()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "id requerido para update")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }
                        @SuppressWarnings("unchecked")
                        Map<String, Object> body = (Map<String, Object>) event.get("body");
                        if (body == null || body.isEmpty()) {
                            response.put("statusCode", 400);
                            response.put("body", gson.toJson(Map.of("error", "body con campos a actualizar requerido")));
                            response.put("headers", Map.of("Content-Type", "application/json"));
                            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                            return response;
                        }
                        Map<String, String> updates = new HashMap<>();
                        for (Object k : body.keySet()) {
                            String key = k.toString();
                            Object v = body.get(key);
                            updates.put(key, v == null ? "" : v.toString());
                        }
                        repo.updateCliente(id, updates);
                        response.put("statusCode", 200);
                        response.put("body", gson.toJson(Map.of("message", "Cliente actualizado correctamente")));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                    default: {
                        response.put("statusCode", 400);
                        response.put("body", gson.toJson(Map.of("error", "Operación inválida. Usa create, get, delete, list, update")));
                        response.put("headers", Map.of("Content-Type", "application/json"));
                        context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
                        return response;
                    }
                }
            }

       
            response.put("statusCode", 400);
            response.put("body", gson.toJson(Map.of("error", "No se pudo interpretar el evento recibido")));
            response.put("headers", Map.of("Content-Type", "application/json"));
            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
            return response;

        } catch (Exception e) {
            context.getLogger().log("Error inesperado: " + e.getMessage() + "\n");
            response.put("statusCode", 500);
            response.put("body", gson.toJson(Map.of("error", e.getMessage())));
            response.put("headers", Map.of("Content-Type", "application/json"));
            context.getLogger().log("Response to return: " + gson.toJson(response) + "\n");
            return response;
        }
    }

    // clase auxiliar para evitar warning (no usada pero aquí por si quieres)
    private static class TipoCliente {
      
    }
}
