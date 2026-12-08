package eu.dodoslav.sctrading.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Vehicle {

    @JsonProperty("id") public int id;
    @JsonProperty("slug") public String slug;
    @JsonProperty("name") public String name;
    @JsonProperty("name_full") public String nameFull;
    @JsonProperty("company_name") public String companyName;
    @JsonProperty("scu") public int scu;
    @JsonProperty("pad_type") public String padType;
    @JsonProperty("container_sizes") public String containerSizes;
    @JsonProperty("is_spaceship") public boolean isSpaceship;
    @JsonProperty("is_quantum_capable") public boolean isQuantumCapable;

    public String displayName() {
        return (nameFull != null && !nameFull.isBlank()) ? nameFull : name;
    }

    /** UEX sometimes returns company_name with HTML entities already encoded. */
    public String manufacturer() {
        String decoded = eu.dodoslav.sctrading.util.Formatters.decodeHtmlEntities(companyName);
        return decoded.isBlank() ? "Unknown" : decoded;
    }

    public boolean canLand() {
        return padType != null && (padType.equals("XS") || padType.equals("S")
            || padType.equals("M") || padType.equals("L"));
    }

    public boolean needsAutoLoad() {
        return scu >= 400;
    }
}
