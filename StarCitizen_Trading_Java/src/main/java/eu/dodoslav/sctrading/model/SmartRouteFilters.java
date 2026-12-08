package eu.dodoslav.sctrading.model;

/** Query-string filters for the Smart Routes page. */
public class SmartRouteFilters {

    public String shipSlug = "";
    public String shipBracket = "";
    public long wallet = 0;
    public String sort = "hour";
    public String system = "";
    public boolean safeOnly = false;
    public boolean sameSystemOnly = false;

    public String getShipSlug() { return shipSlug; }
    public void setShipSlug(String v) { this.shipSlug = v; }

    public String getShipBracket() { return shipBracket; }
    public void setShipBracket(String v) { this.shipBracket = v; }

    public long getWallet() { return wallet; }
    public void setWallet(long v) { this.wallet = v; }

    public String getSort() { return sort; }
    public void setSort(String v) { this.sort = v; }

    public String getSystem() { return system; }
    public void setSystem(String v) { this.system = v; }

    public boolean isSafeOnly() { return safeOnly; }
    public void setSafeOnly(boolean v) { this.safeOnly = v; }

    public boolean isSameSystemOnly() { return sameSystemOnly; }
    public void setSameSystemOnly(boolean v) { this.sameSystemOnly = v; }
}
