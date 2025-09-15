package io.clearstreet.swdn.risk;

import io.clearstreet.swdn.api.RiskApi;
import io.clearstreet.swdn.model.InstrumentType;
import io.clearstreet.swdn.model.Position;
import io.clearstreet.swdn.position.PositionManager;
import io.clearstreet.swdn.price.PriceRepository;
import io.clearstreet.swdn.refdata.ReferenceDataRepository;

public class RiskCalculator implements RiskApi {

  private final PositionManager positionManager;
  private final PriceRepository priceRepository;
  private final ReferenceDataRepository referenceDataRepository;

  private static final double OPTION_UP_SCENARIO = 0.15;
  private static final double OPTION_DOWN_SCENARIO = -0.10;
  private static final double STOCK_UP_SCENARIO = 0.20;
  private static final double STOCK_DOWN_SCENARIO = -0.20;

  public RiskCalculator(PositionManager positionManager, PriceRepository priceRepository,
                        ReferenceDataRepository referenceDataRepository) {
    this.positionManager = positionManager;
    this.priceRepository = priceRepository;
    this.referenceDataRepository = referenceDataRepository;
  }

  @Override
  public double calculateAccountPnl(String accountName) {
    double pnl = 0;
    for (Position position : positionManager.getPositionsForAccount(accountName)) {
      pnl += calculatePositionPnl(position);
    }
    return pnl;
  }

  @Override
  public double calculateMemberPnl(String memberName) {
    double pnl = 0;
    for (Position position : positionManager.getPositionsForMember(memberName)) {
      pnl += calculatePositionPnl(position);
    }
    return pnl;
  }

  @Override
  public double calculateMemberMargin(String memberName) {
    double totalUpScenario = 0;
    double totalDownScenario = 0;

    for (Position position : positionManager.getPositionsForMember(memberName)) {
      var instrument = referenceDataRepository.getInstrument(position.instrumentName()).orElseThrow();
      double price = priceRepository.getPrice(position.instrumentName()).orElseThrow();

      double upScenario;
      double downScenario;

      if (instrument.type() == InstrumentType.OPTION) {
        upScenario = price * position.quantity() * OPTION_UP_SCENARIO;
        downScenario = price * position.quantity() * OPTION_DOWN_SCENARIO;
      } else {
        upScenario = price * position.quantity() * STOCK_UP_SCENARIO;
        downScenario = price * position.quantity() * STOCK_DOWN_SCENARIO;
      }

      totalUpScenario += upScenario;
      totalDownScenario += downScenario;
    }

    return Math.max(totalUpScenario, Math.abs(totalDownScenario));
  }

  private double calculatePositionPnl(Position position) {
    double price = priceRepository.getPrice(position.instrumentName()).orElseThrow();
    return position.quantity() * price - position.initialValue();
  }
}
