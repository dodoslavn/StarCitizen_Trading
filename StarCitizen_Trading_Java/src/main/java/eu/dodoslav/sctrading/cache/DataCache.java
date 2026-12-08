package eu.dodoslav.sctrading.cache;

import eu.dodoslav.sctrading.model.CommodityPrice;
import eu.dodoslav.sctrading.model.InitEntry;
import eu.dodoslav.sctrading.model.Vehicle;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class DataCache {

    private final AtomicReference<List<CommodityPrice>> prices = new AtomicReference<>(Collections.emptyList());
    private final AtomicReference<Map<String, InitEntry>> initData = new AtomicReference<>(Collections.emptyMap());
    private final AtomicReference<List<Vehicle>> vehicles = new AtomicReference<>(Collections.emptyList());
    private final AtomicReference<String> gameVersion = new AtomicReference<>(null);
    private final AtomicReference<Instant> lastUpdate = new AtomicReference<>(null);

    // Key: "idCommodity_idTerminal", side: "sell"|"buy". Values are long —
    // real UEX stock figures exceed int range.
    private final Map<String, Map<String, Long>> confirmedMax = new ConcurrentHashMap<>();

    // Terminal distances: key "id1_id2" -> distance in Gm
    private final AtomicReference<Map<String, Double>> terminalDistances = new AtomicReference<>(Collections.emptyMap());

    public void setPrices(List<CommodityPrice> prices) {
        this.prices.set(Collections.unmodifiableList(prices));
        this.lastUpdate.set(Instant.now());
    }

    public List<CommodityPrice> getPrices() {
        return prices.get();
    }

    public boolean hasData() {
        return !prices.get().isEmpty() && !initData.get().isEmpty();
    }

    public void setInitData(Map<String, InitEntry> data) {
        this.initData.set(Collections.unmodifiableMap(data));
    }

    public Map<String, InitEntry> getInitData() {
        return initData.get();
    }

    public InitEntry getInitEntry(String terminalName) {
        return initData.get().get(terminalName);
    }

    public void setVehicles(List<Vehicle> vehicles) {
        this.vehicles.set(Collections.unmodifiableList(vehicles));
    }

    public List<Vehicle> getVehicles() {
        return vehicles.get();
    }

    public void setGameVersion(String version) {
        this.gameVersion.set(version);
    }

    public String getGameVersion() {
        return gameVersion.get();
    }

    public Instant getLastUpdate() {
        return lastUpdate.get();
    }

    public void setConfirmedMax(String key, String side, long value) {
        confirmedMax.computeIfAbsent(key, k -> new ConcurrentHashMap<>()).put(side, value);
    }

    public Long getConfirmedMax(String key, String side) {
        Map<String, Long> entry = confirmedMax.get(key);
        return entry != null ? entry.get(side) : null;
    }

    public void importConfirmedMax(Map<String, Map<String, Long>> data) {
        confirmedMax.clear();
        if (data != null) {
            data.forEach((key, sides) -> confirmedMax.put(key, new ConcurrentHashMap<>(sides)));
        }
    }

    public Map<String, Map<String, Long>> exportConfirmedMax() {
        return Collections.unmodifiableMap(confirmedMax);
    }

    public void setTerminalDistances(Map<String, Double> distances) {
        this.terminalDistances.set(Collections.unmodifiableMap(distances));
    }

    public Map<String, Double> getTerminalDistances() {
        return terminalDistances.get();
    }

    public Double getTerminalDistance(int fromId, int toId) {
        Double d = terminalDistances.get().get(fromId + "_" + toId);
        return d != null ? d : terminalDistances.get().get(toId + "_" + fromId);
    }
}
