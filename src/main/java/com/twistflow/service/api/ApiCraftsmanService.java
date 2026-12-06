package com.twistflow.service.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.twistflow.model.Craftsman;
import com.twistflow.service.CraftsmanService;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ApiCraftsmanService implements CraftsmanService {

    private static final Type LIST_TYPE = new TypeToken<List<Craftsman>>() {}.getType();

    @Override
    public List<Craftsman> getAll() {
        String json = ApiClient.get("/api/craftsmen");
        return ApiClient.gson().fromJson(json, LIST_TYPE);
    }

    @Override
    public Craftsman findById(String id) {
        String json = ApiClient.get("/api/craftsmen/" + encode(id));
        return ApiClient.gson().fromJson(json, Craftsman.class);
    }

    @Override
    public int getTotalRegistered() {
        return getAll().size();
    }

    @Override
    public List<String> getKecamatan() {
        Set<String> set = new LinkedHashSet<>(List.of(
                "Bogor Barat", "Bogor Selatan", "Bogor Tengah",
                "Bogor Timur", "Bogor Utara", "Tanah Sareal"
        ));
        for (Craftsman c : getAll()) {
            if (c.getKecamatan() != null && !c.getKecamatan().isBlank()) {
                set.add(c.getKecamatan());
            }
        }
        return new ArrayList<>(set);
    }

    @Override
    public Craftsman add(String name, String kecamatan, List<String> skills, int capacity) {
        Map<String, Object> body = Map.of(
                "name", name,
                "kecamatan", kecamatan,
                "skills", skills,
                "capacity", capacity
        );
        String json = ApiClient.post("/api/craftsmen", body);
        return ApiClient.gson().fromJson(json, Craftsman.class);
    }

    @Override
    public Craftsman update(String id, String name, String kecamatan, List<String> skills,
            int capacity, boolean active, String note) {
        Map<String, Object> body = Map.of(
                "name", name,
                "kecamatan", kecamatan,
                "skills", skills,
                "capacity", capacity,
                "active", active,
                "note", note == null ? "" : note
        );
        String json = ApiClient.put("/api/craftsmen/" + encode(id), body);
        return ApiClient.gson().fromJson(json, Craftsman.class);
    }

    @Override
    public void delete(String id) {
        ApiClient.delete("/api/craftsmen/" + encode(id));
    }

    @Override
    public void setDayAvailable(String id, int dayIndex, boolean available) {
        try {
            String raw = ApiClient.get("/api/craftsmen/" + encode(id));
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            JsonArray days = obj.getAsJsonArray("days");
            if (days != null && dayIndex >= 0 && dayIndex < days.size()) {
                days.set(dayIndex, ApiClient.gson().toJsonTree(available));
                ApiClient.put("/api/craftsmen/" + encode(id), obj);
            }
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    public List<String> getAssignmentHistory(String id) {
        String raw = ApiClient.get("/api/craftsmen/" + encode(id));
        JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
        List<String> history = new ArrayList<>();
        if (obj.has("assignmentHistory") && obj.get("assignmentHistory").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("assignmentHistory")) {
                history.add(el.getAsString());
            }
        }
        return history;
    }

    @Override
    public void addAssignmentHistory(String id, String text) {
        try {
            String raw = ApiClient.get("/api/craftsmen/" + encode(id));
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            JsonArray arr = obj.has("assignmentHistory") && obj.get("assignmentHistory").isJsonArray()
                    ? obj.getAsJsonArray("assignmentHistory")
                    : new JsonArray();
            JsonArray updated = new JsonArray();
            updated.add(text);
            for (JsonElement el : arr) {
                updated.add(el);
            }
            obj.add("assignmentHistory", updated);
            ApiClient.put("/api/craftsmen/" + encode(id), obj);
        } catch (RuntimeException ignored) {
        }
    }

    private String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}