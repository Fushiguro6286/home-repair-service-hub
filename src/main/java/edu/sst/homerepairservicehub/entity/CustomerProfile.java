package edu.sst.homerepairservicehub.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * A customer who raises repair requests. The description holds a general
 * service area only (no private address), and the tags name that area.
 */
@Entity
@Table(name = "customer_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uk_customer_profiles_email", columnNames = "email"))
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Stored in lower case, so the unique constraint is effectively case-insensitive. */
    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 500)
    private String description;

    @ElementCollection
    @CollectionTable(name = "customer_profile_tags",
            joinColumns = @JoinColumn(name = "customer_profile_id"))
    @Column(name = "tag", nullable = false, length = 50)
    private List<String> tags = new ArrayList<>();

    protected CustomerProfile() {
        // for JPA
    }

    public CustomerProfile(String name, String email, String description, List<String> tags) {
        this.name = name;
        this.email = email;
        this.description = description;
        setTags(tags);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    /** Replaces the tags in place so Hibernate keeps tracking the same collection. */
    public void setTags(List<String> tags) {
        this.tags.clear();
        if (tags != null) {
            this.tags.addAll(tags);
        }
    }
}
