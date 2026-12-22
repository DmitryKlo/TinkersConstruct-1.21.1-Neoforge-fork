package slimeknights.tconstruct.smeltery.block.entity.scripted;

/** Position occupied by a scripted furnace component. */
public enum FurnacePosition {
  ANY,
  FLOOR,
  WALL,
  FRAME,
  CEILING;

  public static FurnacePosition parse(String value) {
    return valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
  }

  public boolean accepts(FurnacePosition actual) {
    return this == ANY || this == actual;
  }
}
