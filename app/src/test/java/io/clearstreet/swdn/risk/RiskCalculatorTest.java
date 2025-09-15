package io.clearstreet.swdn.risk;

import io.clearstreet.swdn.model.Position;
import io.clearstreet.swdn.position.PositionManager;
import io.clearstreet.swdn.price.PriceRepository;
import io.clearstreet.swdn.refdata.ReferenceDataRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static io.clearstreet.swdn.Fixtures.*;

@ExtendWith(MockitoExtension.class)
class RiskCalculatorTest {

  public static final double DELTA = 0.0001;
  @Mock
  private PriceRepository priceRepository;
  @Mock
  private PositionManager positionManager;
  @Mock
  private ReferenceDataRepository referenceDataRepository;

  @Test
  void calculateAccountPnl() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository,
        referenceDataRepository);
    Mockito.when(positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()))
        .thenReturn(List.of((JP_MORGAN_POSITION_1)));
    Mockito.when(priceRepository.getPrice(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(100.0));

    // When
    double accountPnl = riskCalculator.calculateAccountPnl(JP_MORGAN_ACCOUNT_1.accountName());

    // Then
    double expectedPnl =
        100.0 * JP_MORGAN_POSITION_1.quantity() - JP_MORGAN_POSITION_1.initialValue();
    Assertions.assertEquals(expectedPnl, accountPnl, DELTA);
  }

  @Test
  void calculateMemberPnl() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository,
        referenceDataRepository);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of(JP_MORGAN_POSITION_1, JP_MORGAN_POSITION_3));
    Mockito.when(priceRepository.getPrice(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(100.0));
    Mockito.when(priceRepository.getPrice(TSLA_STOCK.instrumentName()))
        .thenReturn(Optional.of(100.0));

    // When
    double memberPnl = riskCalculator.calculateMemberPnl(JP_MORGAN.memberName());

    // Then
    double expectedPnl =
        100.0 * (JP_MORGAN_POSITION_1.quantity() + JP_MORGAN_POSITION_2.quantity()) - (
            JP_MORGAN_POSITION_1.initialValue() + JP_MORGAN_POSITION_2.initialValue());
    Assertions.assertEquals(expectedPnl, memberPnl, DELTA);
  }

  @Test
  void calculateMarginForStockPositions() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of(IBM_STOCK_POSITION));
    Mockito.when(referenceDataRepository.getInstrument(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(IBM_STOCK));
    Mockito.when(priceRepository.getPrice(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(100.0));

    // When
    double margin = riskCalculator.calculateMemberMargin(JP_MORGAN.memberName());

    // Then
    double expectedMargin = IBM_STOCK_POSITION.quantity() * 100.0 * 0.20; // 20% up scenario
    Assertions.assertEquals(expectedMargin, margin, DELTA);
  }

  @Test
  void calculateMarginForOptionPositions() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of(IBM_OPTION_POSITION));
    Mockito.when(referenceDataRepository.getInstrument(IBM_OPTION.instrumentName()))
        .thenReturn(Optional.of(IBM_OPTION));
    Mockito.when(priceRepository.getPrice(IBM_OPTION.instrumentName()))
        .thenReturn(Optional.of(100.0));

    // When
    double margin = riskCalculator.calculateMemberMargin(JP_MORGAN.memberName());

    // Then
    double expectedMargin = IBM_OPTION_POSITION.quantity() * 100.0 * 0.15; // 15% up scenario
    Assertions.assertEquals(expectedMargin, margin, DELTA);
  }

  @Test
  void calculateMarginForMixedPositions() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of(IBM_STOCK_POSITION, IBM_OPTION_POSITION));
    Mockito.when(referenceDataRepository.getInstrument(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(IBM_STOCK));
    Mockito.when(referenceDataRepository.getInstrument(IBM_OPTION.instrumentName()))
        .thenReturn(Optional.of(IBM_OPTION));
    Mockito.when(priceRepository.getPrice(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(100.0));
    Mockito.when(priceRepository.getPrice(IBM_OPTION.instrumentName()))
        .thenReturn(Optional.of(100.0));

    // When
    double margin = riskCalculator.calculateMemberMargin(JP_MORGAN.memberName());

    // Then
    double stockUpScenario = IBM_STOCK_POSITION.quantity() * 100.0 * 0.20;
    double optionUpScenario = IBM_OPTION_POSITION.quantity() * 100.0 * 0.15;
    double expectedMargin = stockUpScenario + optionUpScenario;
    Assertions.assertEquals(expectedMargin, margin, DELTA);
  }

  @Test
  void calculateMarginForDownScenarioHigher() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Position largeShortPosition = new Position("test_account", IBM_STOCK.instrumentName(), -1000.0, -50000.0);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of(largeShortPosition));
    Mockito.when(referenceDataRepository.getInstrument(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(IBM_STOCK));
    Mockito.when(priceRepository.getPrice(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.of(100.0));

    // When
    double margin = riskCalculator.calculateMemberMargin(JP_MORGAN.memberName());

    // Then
    double expectedMargin = Math.abs(largeShortPosition.quantity() * 100.0 * -0.20); // 20% down scenario
    Assertions.assertEquals(expectedMargin, margin, DELTA);
  }

  @Test
  void calculatePnlWithMissingPrice() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()))
        .thenReturn(List.of(IBM_STOCK_POSITION));
    Mockito.when(priceRepository.getPrice(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.empty());

    // When & Then
    Assertions.assertThrows(
        RuntimeException.class,
        () -> riskCalculator.calculateAccountPnl(JP_MORGAN_ACCOUNT_1.accountName())
    );
  }

  @Test
  void calculateMarginWithMissingInstrument() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of(IBM_STOCK_POSITION));
    Mockito.when(referenceDataRepository.getInstrument(IBM_STOCK.instrumentName()))
        .thenReturn(Optional.empty());

    // When & Then
    Assertions.assertThrows(
        RuntimeException.class,
        () -> riskCalculator.calculateMemberMargin(JP_MORGAN.memberName())
    );
  }

  @Test
  void calculatePnlForEmptyPositions() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()))
        .thenReturn(List.of());

    // When
    double pnl = riskCalculator.calculateAccountPnl(JP_MORGAN_ACCOUNT_1.accountName());

    // Then
    Assertions.assertEquals(0.0, pnl, DELTA);
  }

  @Test
  void calculateMarginForEmptyPositions() {
    // Given
    RiskCalculator riskCalculator = new RiskCalculator(positionManager, priceRepository, referenceDataRepository);
    Mockito.when(positionManager.getPositionsForMember(JP_MORGAN.memberName()))
        .thenReturn(List.of());

    // When
    double margin = riskCalculator.calculateMemberMargin(JP_MORGAN.memberName());

    // Then
    Assertions.assertEquals(0.0, margin, DELTA);
  }
}