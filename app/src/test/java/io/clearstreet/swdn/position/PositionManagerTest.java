package io.clearstreet.swdn.position;

import io.clearstreet.swdn.model.Position;
import io.clearstreet.swdn.model.Trade;
import io.clearstreet.swdn.model.TradeSide;
import io.clearstreet.swdn.model.TradeType;
import io.clearstreet.swdn.refdata.ReferenceDataRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mock.Strictness;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.clearstreet.swdn.Fixtures.*;

@ExtendWith(MockitoExtension.class)
class PositionManagerTest {

  public static final double DELTA = 0.001;
  @Mock(strictness = Strictness.LENIENT)
  private ReferenceDataRepository referenceDataRepository;

  @Test
  void enterSingleBuyTrade() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW,
            50.0)));

    // Then
    Assertions.assertEquals(1,
        positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()).size());
    Position position = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName())
        .get(0);
    Assertions.assertEquals(100.0, position.quantity(), DELTA);
    Assertions.assertEquals(IBM_STOCK.instrumentName(), position.instrumentName());
    Assertions.assertEquals(5000.0, position.initialValue(), DELTA);
  }

  @Test
  void enterSingleSellTrade() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.SELL, TradeType.NEW,
            50.0)));

    // Then
    Assertions.assertEquals(1,
        positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()).size());
    Position position = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName())
        .get(0);
    Assertions.assertEquals(-100.0, position.quantity(), DELTA);
    Assertions.assertEquals(IBM_STOCK.instrumentName(), position.instrumentName());
    Assertions.assertEquals(-5000.0, position.initialValue(), DELTA);
  }

  @Test
  void enterNetZeroTrades() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW,
            50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade2", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.SELL, TradeType.NEW,
            49.0)));

    // Then
    Assertions.assertEquals(1,
        positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()).size());
    Position position = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName())
        .get(0);
    Assertions.assertEquals(0.0, position.quantity(), DELTA);
    Assertions.assertEquals(IBM_STOCK.instrumentName(), position.instrumentName());
    Assertions.assertEquals(100.0, position.initialValue(), DELTA);
  }

  @Test
  void cancelTrade() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW,
            50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.CANCEL,
            50.0)));

    // Then
    Assertions.assertEquals(0,
        positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()).size());
  }

  @Test
  void amendTradePrice() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW,
            50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.REPLACE,
            51.0)));

    // Then
    Assertions.assertEquals(1,
        positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()).size());

    Position position = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName())
        .get(0);
    Assertions.assertEquals(5100.0, position.initialValue(), DELTA);
    Assertions.assertEquals(100.0, position.quantity(), DELTA);
  }

  @Test
  void amendNonExistingTrade() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW,
            50.0)));
    Assertions.assertFalse(positionManager.enterTrade(
        new Trade("trade2", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.REPLACE,
            51.0)));

    // Then
    Assertions.assertEquals(1,
        positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName()).size());

    Position position = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName())
        .get(0);
    Assertions.assertEquals(5000.0, position.initialValue(), DELTA);
    Assertions.assertEquals(100.0, position.quantity(), DELTA);
  }

  @Test
  void multipleBuyTradesForSameInstrument() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW, 50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade2", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 50.0,
            TradeSide.BUY, TradeType.NEW, 51.0)));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(1, positions.size());
    Position position = positions.get(0);
    Assertions.assertEquals(150.0, position.quantity(), DELTA);
    Assertions.assertEquals(7550.0, position.initialValue(), DELTA); // (100 * 50) + (50 * 51)
  }

  @Test
  void cancelAndReplaceSequence() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When - Create trade, replace it, then cancel it
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW, 50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.REPLACE, 55.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.CANCEL, 55.0)));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(0, positions.size());
  }

  @Test
  void multipleInstrumentPositions() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When - Trade in multiple instruments
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW, 50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade2", JP_MORGAN_ACCOUNT_1.accountName(), TSLA_STOCK.instrumentName(), 50.0,
            TradeSide.SELL, TradeType.NEW, 150.0)));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(2, positions.size());

    Position ibmPosition = positions.stream()
        .filter(p -> p.instrumentName().equals(IBM_STOCK.instrumentName()))
        .findFirst()
        .orElseThrow();
    Assertions.assertEquals(100.0, ibmPosition.quantity(), DELTA);
    Assertions.assertEquals(5000.0, ibmPosition.initialValue(), DELTA);

    Position tslaPosition = positions.stream()
        .filter(p -> p.instrumentName().equals(TSLA_STOCK.instrumentName()))
        .findFirst()
        .orElseThrow();
    Assertions.assertEquals(-50.0, tslaPosition.quantity(), DELTA);
    Assertions.assertEquals(-7500.0, tslaPosition.initialValue(), DELTA);
  }

  @Test
  void replaceTradeWithDifferentQuantity() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW, 50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 150.0,
            TradeSide.BUY, TradeType.REPLACE, 50.0)));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(1, positions.size());
    Position position = positions.get(0);
    Assertions.assertEquals(150.0, position.quantity(), DELTA);
    Assertions.assertEquals(7500.0, position.initialValue(), DELTA);
  }

  @Test
  void replaceBuyTradeWithSell() {
    // Given
    PositionManager positionManager = getPositionManager();

    // When
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.BUY, TradeType.NEW, 50.0)));
    Assertions.assertTrue(positionManager.enterTrade(
        new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(), IBM_STOCK.instrumentName(), 100.0,
            TradeSide.SELL, TradeType.REPLACE, 51.0)));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(1, positions.size());
    Position position = positions.get(0);
    Assertions.assertEquals(-100.0, position.quantity(), DELTA);
    Assertions.assertEquals(-5100.0, position.initialValue(), DELTA);
  }

  @Test
  void replaceTradeWithDifferentInstrument() {
    // Given
    PositionManager positionManager = getPositionManager();

    Trade originalTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.NEW, 50.0);
    Trade replacementTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        TSLA_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.REPLACE, 150.0);

    // When
    Assertions.assertTrue(positionManager.enterTrade(originalTrade));
    Assertions.assertTrue(positionManager.enterTrade(replacementTrade));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(1, positions.size());
    Position position = positions.get(0);
    Assertions.assertEquals(TSLA_STOCK.instrumentName(), position.instrumentName());
    Assertions.assertEquals(100.0, position.quantity(), DELTA);
    Assertions.assertEquals(15000.0, position.initialValue(), DELTA);
  }

  @Test
  void replaceTradeWithDifferentAccount() {
    // Given
    PositionManager positionManager = getPositionManager();

    Trade originalTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.NEW, 50.0);
    Trade replacementTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_2.accountName(),
        IBM_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.REPLACE, 50.0);

    // When
    Assertions.assertTrue(positionManager.enterTrade(originalTrade));
    Assertions.assertTrue(positionManager.enterTrade(replacementTrade));

    // Then
    List<Position> positions1 = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(0, positions1.size());

    List<Position> positions2 = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_2.accountName());
    Assertions.assertEquals(1, positions2.size());
    Position position = positions2.get(0);
    Assertions.assertEquals(100.0, position.quantity(), DELTA);
    Assertions.assertEquals(5000.0, position.initialValue(), DELTA);
  }

  @Test
  void replaceTradeWithZeroQuantity() {
    // Given
    PositionManager positionManager = getPositionManager();

    Trade originalTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.NEW, 50.0);
    Trade replacementTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 0.0, TradeSide.BUY, TradeType.REPLACE, 50.0);

    // When
    Assertions.assertTrue(positionManager.enterTrade(originalTrade));
    Assertions.assertTrue(positionManager.enterTrade(replacementTrade));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(1, positions.size());
    Position position = positions.get(0);
    Assertions.assertEquals(0.0, position.quantity(), DELTA);
    Assertions.assertEquals(0.0, position.initialValue(), DELTA);
  }

  @Test
  void getPositionsForNonExistentMember() {
    // Given
    PositionManager positionManager = getPositionManager();
    Mockito.when(referenceDataRepository.getMemberAccounts("nonexistent"))
        .thenReturn(Set.of());

    // When
    List<Position> positions = positionManager.getPositionsForMember("nonexistent");

    // Then
    Assertions.assertEquals(0, positions.size());
  }

  @Test
  void getPositionsForNonExistentAccount() {
    // Given & When
    PositionManager positionManager = getPositionManager();
    List<Position> positions = positionManager.getPositionsForAccount("nonexistent");

    // Then
    Assertions.assertEquals(0, positions.size());
  }

  @Test
  void multipleTradesWithSameIdDifferentTypes() {
    // Test sequence: NEW -> CANCEL -> NEW (same trade ID)
    // Given
    PositionManager positionManager = getPositionManager();

    Trade newTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.NEW, 50.0);
    Trade cancelTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 100.0, TradeSide.BUY, TradeType.CANCEL, 50.0);
    Trade reuseTrade = new Trade("trade1", JP_MORGAN_ACCOUNT_1.accountName(),
        IBM_STOCK.instrumentName(), 200.0, TradeSide.BUY, TradeType.NEW, 60.0);

    // When
    Assertions.assertTrue(positionManager.enterTrade(newTrade));
    Assertions.assertTrue(positionManager.enterTrade(cancelTrade));
    Assertions.assertTrue(positionManager.enterTrade(reuseTrade));

    // Then
    List<Position> positions = positionManager.getPositionsForAccount(JP_MORGAN_ACCOUNT_1.accountName());
    Assertions.assertEquals(1, positions.size());
    Position position = positions.get(0);
    Assertions.assertEquals(200.0, position.quantity(), DELTA);
    Assertions.assertEquals(12000.0, position.initialValue(), DELTA);
  }

  private PositionManager getPositionManager() {
        PositionManager positionManager = new PositionManager(referenceDataRepository);
        Mockito.when(referenceDataRepository.getInstrument(IBM_STOCK.instrumentName()))
            .thenReturn(Optional.of(IBM_STOCK));
        Mockito.when(referenceDataRepository.getInstrument(TSLA_STOCK.instrumentName()))
            .thenReturn(Optional.of(TSLA_STOCK));
        Mockito.when(referenceDataRepository.getMember(JP_MORGAN.memberName()))
            .thenReturn(Optional.of(JP_MORGAN));
        Mockito.when(referenceDataRepository.getAccount(JP_MORGAN_ACCOUNT_1.accountName()))
            .thenReturn(Optional.of(JP_MORGAN_ACCOUNT_1));
        Mockito.when(referenceDataRepository.getMemberAccounts(JP_MORGAN.memberName()))
            .thenReturn(Set.of(JP_MORGAN_ACCOUNT_1.accountName(), JP_MORGAN_ACCOUNT_2.accountName()));
        return positionManager;
    }
}