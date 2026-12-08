package eu.dodoslav.sctrading.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SolarSystem {

    @JsonProperty("id") public int id;
    @JsonProperty("name") public String name;
    @JsonProperty("code") public String code;
}
