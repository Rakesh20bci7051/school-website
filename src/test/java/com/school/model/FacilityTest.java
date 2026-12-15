package com.school.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FacilityTest {

    @Test
    void includesLegacyPhotoBeforeAdditionalPhotos() {
        Facility facility = new Facility();
        facility.setPhotoPath("images/legacy.jpg");
        facility.setPhotoPaths(List.of("images/library-1.jpg", "images/library-2.jpg"));

        assertEquals(List.of("images/legacy.jpg", "images/library-1.jpg", "images/library-2.jpg"),
                facility.getAllPhotoPaths());
    }

    @Test
    void returnsAdditionalPhotosWhenNoLegacyPhotoExists() {
        Facility facility = new Facility();
        facility.setPhotoPaths(List.of("images/lab-1.jpg", "images/lab-2.jpg"));

        assertEquals(List.of("images/lab-1.jpg", "images/lab-2.jpg"), facility.getAllPhotoPaths());
    }
}
