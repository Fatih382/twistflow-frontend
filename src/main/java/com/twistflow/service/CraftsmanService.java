package com.twistflow.service;

import com.twistflow.model.*;
import java.util.List;

/**
 * KONTRAK layar Pengrajin (dipakai juga oleh Penugasan, Distribusi, dan QC).
 */
public interface CraftsmanService {

    List<Craftsman> getAll();

    Craftsman findById(String id);

    int getTotalRegistered();

    List<String> getKecamatan();

    Craftsman add(String name, String kecamatan, List<String> skills, int capacity);

    Craftsman update(String id, String name, String kecamatan, List<String> skills, int capacity, boolean active, String note);

    void delete(String id);

    void setDayAvailable(String id, int dayIndex, boolean available);

    List<String> getAssignmentHistory(String id);

    void addAssignmentHistory(String id, String text);

}