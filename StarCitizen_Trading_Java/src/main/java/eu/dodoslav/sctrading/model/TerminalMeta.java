package eu.dodoslav.sctrading.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TerminalMeta {

    @JsonProperty("id") public int id;
    @JsonProperty("nickname") public String nickname;
    @JsonProperty("id_star_system") public int idStarSystem;

    @JsonProperty("planet_name") public String planetName;
    @JsonProperty("moon_name") public String moonName;
    @JsonProperty("orbit_name") public String orbitName;
    @JsonProperty("space_station_name") public String spaceStationName;
    @JsonProperty("city_name") public String cityName;
    @JsonProperty("outpost_name") public String outpostName;

    @JsonProperty("has_freight_elevator") public boolean hasFreightElevator;
    @JsonProperty("has_docking_port") public boolean hasDockingPort;
    @JsonProperty("is_auto_load") public boolean isAutoLoad;
}
