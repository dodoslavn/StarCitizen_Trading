package eu.dodoslav.sctrading.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CommodityPrice {

    @JsonProperty("id_commodity") public int idCommodity;
    @JsonProperty("commodity_name") public String commodityName;
    @JsonProperty("id_terminal") public int idTerminal;
    @JsonProperty("terminal_name") public String terminalName;
    @JsonProperty("container_sizes") public String containerSizes;

    @JsonProperty("price_buy") public double priceBuy;
    @JsonProperty("price_buy_avg") public double priceBuyAvg;
    @JsonProperty("price_sell") public double priceSell;
    @JsonProperty("price_sell_avg") public double priceSellAvg;

    @JsonProperty("scu_buy") public long scuBuy;
    @JsonProperty("scu_buy_avg") public long scuBuyAvg;
    @JsonProperty("scu_sell_stock") public long scuSellStock;
    @JsonProperty("scu_sell_stock_avg") public long scuSellStockAvg;
    @JsonProperty("scu_sell") public long scuSell;
    @JsonProperty("scu_sell_avg") public long scuSellAvg;

    @JsonProperty("status_buy") public int statusBuy;
    @JsonProperty("status_sell") public int statusSell;
    @JsonProperty("date_modified") public long dateModified;

    public String inventoryKey() {
        return idCommodity + "_" + idTerminal;
    }
}
