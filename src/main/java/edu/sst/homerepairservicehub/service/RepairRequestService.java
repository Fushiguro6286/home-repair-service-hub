package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.ResourceNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RepairRequestService {

    private static final String RESOURCE = "Repair request";

    private final RepairRequestRepository requestRepository;
    private final CustomerProfileRepository profileRepository;

    public RepairRequestService(RepairRequestRepository requestRepository,
                                CustomerProfileRepository profileRepository) {
        this.requestRepository = requestRepository;
        this.profileRepository = profileRepository;
    }

    /** The owner must exist (404 otherwise). */
    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = profileRepository.findById(request.ownerId())
                .orElseThrow(() -> new ResourceNotFoundException(CustomerProfileService.RESOURCE, request.ownerId()));
        RepairRequest repairRequest = new RepairRequest(
                request.title().trim(), request.description().trim(), Tags.normalize(request.tags()), owner);
        return toResponse(requestRepository.save(repairRequest));
    }

    public List<RepairRequestResponse> findAll() {
        return requestRepository.findAll(Sort.by("id")).stream().map(RepairRequestService::toResponse).toList();
    }

    public RepairRequestResponse findById(Long id) {
        return toResponse(getRequest(id));
    }

    /** PUT: title, description and tags are overwritten; id and owner are kept. */
    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = getRequest(id);
        repairRequest.setTitle(request.title().trim());
        repairRequest.setDescription(request.description().trim());
        repairRequest.setTags(Tags.normalize(request.tags()));
        return toResponse(requestRepository.save(repairRequest));
    }

    /** PATCH: null (or omitted) fields are left as they are. */
    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = getRequest(id);
        if (request.title() != null) {
            repairRequest.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            repairRequest.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            repairRequest.setTags(Tags.normalize(request.tags()));
        }
        return toResponse(requestRepository.save(repairRequest));
    }

    public List<RepairRequestResponse> searchByTag(String tag) {
        return requestRepository.findDistinctByTag(Tags.requireSearchTag(tag)).stream()
                .map(RepairRequestService::toResponse).toList();
    }

    /** Checks that the customer exists first, so an unknown owner gives 404 rather than an empty list. */
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException(CustomerProfileService.RESOURCE, ownerId);
        }
        return requestRepository.findByOwner_Id(ownerId).stream()
                .sorted(Comparator.comparing(RepairRequest::getId))
                .map(RepairRequestService::toResponse)
                .toList();
    }

    private RepairRequest getRequest(Long id) {
        return requestRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    private static RepairRequestResponse toResponse(RepairRequest repairRequest) {
        CustomerProfile owner = repairRequest.getOwner();
        return new RepairRequestResponse(
                repairRequest.getId(),
                repairRequest.getTitle(),
                repairRequest.getDescription(),
                List.copyOf(repairRequest.getTags()),
                owner.getId(),
                owner.getName());
    }
}
