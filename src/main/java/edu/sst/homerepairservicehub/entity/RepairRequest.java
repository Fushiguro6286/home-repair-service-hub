package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

/**
 * A repair request (the "listing") raised by one customer. Many requests can
 * belong to the same {@link CustomerProfile}; every request has exactly one owner.
 */
@Entity
@Table(name = "repair_requests")
public class RepairRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    /** Batch-loaded, so listing N requests does not run one tag query per request. */
    @ElementCollection
    @BatchSize(size = 50)
    @CollectionTable(name = "repair_request_tags",
            joinColumns = @JoinColumn(name = "repair_request_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private List<String> tags = new ArrayList<>();

    /** Named "owner" so the derived query RepairRequestRepository.findByOwner_Id works. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_repair_requests_customer"))
    private CustomerProfile owner;

    protected RepairRequest() {
        // for JPA
    }

    public RepairRequest(String title, String description, List<String> tags, CustomerProfile owner) {
        this.title = title;
        this.description = description;
        this.owner = owner;
        setTags(tags);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags.clear();
        if (tags != null) {
            this.tags.addAll(tags);
        }
    }

    public CustomerProfile getOwner() {
        return owner;
    }
}
