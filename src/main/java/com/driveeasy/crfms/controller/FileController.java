package com.driveeasy.crfms.controller;

import com.driveeasy.crfms.entity.CustomerVerification;
import com.driveeasy.crfms.entity.RentalInspection;
import com.driveeasy.crfms.entity.User;
import com.driveeasy.crfms.repository.RentalInspectionRepository;
import com.driveeasy.crfms.repository.UserRepository;
import com.driveeasy.crfms.service.CustomerVerificationService;
import com.driveeasy.crfms.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;

@Controller
@RequestMapping("/files")
public class FileController {

    private final FileStorageService fileStorageService;
    private final CustomerVerificationService verificationService;
    private final RentalInspectionRepository inspectionRepository;
    private final UserRepository userRepository;

    public FileController(
            FileStorageService fileStorageService,
            CustomerVerificationService verificationService,
            RentalInspectionRepository inspectionRepository,
            UserRepository userRepository) {
        this.fileStorageService = fileStorageService;
        this.verificationService = verificationService;
        this.inspectionRepository = inspectionRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/verification/{id}/{docType}")
    public ResponseEntity<Resource> viewVerificationDocument(
            @PathVariable Long id,
            @PathVariable String docType,
            Principal principal) {

        User requester = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        CustomerVerification cv = verificationService.getById(id);

        boolean isStaffOrAdmin = requester.getRole() == User.Role.ADMIN
                || requester.getRole() == User.Role.BRANCH_STAFF;
        boolean isOwner = cv.getUser().getId().equals(requester.getId());

        if (!isStaffOrAdmin && !isOwner) {
            return ResponseEntity.status(403).build();
        }

        String path = "cnic".equalsIgnoreCase(docType)
                ? cv.getCnicDocumentPath()
                : cv.getLicenseDocumentPath();

        if (path == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = fileStorageService.loadAsResource(path);
        return buildFileResponse(resource, path);
    }

    @GetMapping("/inspection/{id}")
    public ResponseEntity<Resource> viewInspectionPhoto(
            @PathVariable Long id,
            Principal principal) {

        User requester = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        RentalInspection inspection = inspectionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Inspection not found."));

        boolean isStaffOrAdmin = requester.getRole() == User.Role.ADMIN
                || requester.getRole() == User.Role.BRANCH_STAFF;
        boolean isOwner = inspection.getBooking().getCustomer().getId().equals(requester.getId());

        if (!isStaffOrAdmin && !isOwner) {
            return ResponseEntity.status(403).build();
        }
        if (inspection.getPhotoPath() == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = fileStorageService.loadAsResource(inspection.getPhotoPath());
        return buildFileResponse(resource, inspection.getPhotoPath());
    }

    private ResponseEntity<Resource> buildFileResponse(Resource resource, String path) {
        String lower = path.toLowerCase();
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (lower.endsWith(".pdf")) {
            mediaType = MediaType.APPLICATION_PDF;
        } else if (lower.endsWith(".png")) {
            mediaType = MediaType.IMAGE_PNG;
        } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            mediaType = MediaType.IMAGE_JPEG;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
