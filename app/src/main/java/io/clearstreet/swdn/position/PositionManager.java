package io.clearstreet.swdn.position;

import io.clearstreet.swdn.api.PositionApi;
import io.clearstreet.swdn.api.TradeApi;
import io.clearstreet.swdn.model.Position;
import io.clearstreet.swdn.model.Trade;
import io.clearstreet.swdn.model.TradeSide;
import io.clearstreet.swdn.refdata.ReferenceDataRepository;

import java.util.*;

public class PositionManager implements TradeApi, PositionApi {

  private final ReferenceDataRepository referenceDataManager;
  private final Map<String, Trade> tradesByTradeId = new HashMap<>();

  public PositionManager(ReferenceDataRepository referenceDataManager) {
    this.referenceDataManager = referenceDataManager;
  }

  @Override
  public boolean enterTrade(Trade trade) {
    switch (trade.tradeType()) {
      case NEW -> {
        tradesByTradeId.put(trade.tradeId(), trade);
        return true;
      }
      case REPLACE -> {
        if (!tradesByTradeId.containsKey(trade.tradeId())) {
          return false;
        }
        tradesByTradeId.put(trade.tradeId(), trade);
        return true;
      }
      case CANCEL -> {
        return tradesByTradeId.remove(trade.tradeId()) != null;
      }
      default -> {
        return false;
      }
    }
  }

  @Override
  public List<Position> getPositionsForMember(String memberName) {
    Map<String, Position> positionsByInstrument = new HashMap<>();

    // Get all account names for the member
    Set<String> memberAccountNames = referenceDataManager.getMemberAccounts(memberName);

    // Aggregate positions across all accounts of the member
    for (Trade trade : tradesByTradeId.values()) {
      if (memberAccountNames.contains(trade.accountName())) {
        String instrumentName = trade.instrumentName();
        Position existing = positionsByInstrument.getOrDefault(instrumentName,
            new Position(memberName, instrumentName, 0, 0));

        double quantityChange = trade.side() == TradeSide.BUY ? trade.quantity() : -trade.quantity();

        positionsByInstrument.put(instrumentName, new Position(
            memberName,
            instrumentName,
            existing.quantity() + quantityChange,
            existing.initialValue() + (trade.side() == TradeSide.BUY ? trade.quantity() * trade.price() : -trade.quantity() * trade.price())
        ));
      }
    }

    return new ArrayList<>(positionsByInstrument.values());
  }

  @Override
  public List<Position> getPositionsForAccount(String accountName) {
    Map<String, Position> positionsByInstrument = new HashMap<>();

    for (Trade trade : tradesByTradeId.values()) {
      if (trade.accountName().equals(accountName)) {
        String instrumentName = trade.instrumentName();
        Position existing = positionsByInstrument.getOrDefault(instrumentName,
            new Position(accountName, instrumentName, 0, 0));

        double quantityChange = trade.side() == TradeSide.BUY ? trade.quantity() : -trade.quantity();

        positionsByInstrument.put(instrumentName, new Position(
            accountName,
            instrumentName,
            existing.quantity() + quantityChange,
            existing.initialValue() + (trade.side() == TradeSide.BUY ? trade.quantity() * trade.price() : -trade.quantity() * trade.price())
        ));
      }
    }

    return new ArrayList<>(positionsByInstrument.values());
  }
}
