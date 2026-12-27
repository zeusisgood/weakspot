package io.github.zeusisgood.weakspot.common;

/** クライアントからの要求の間隔（tick）。HitBudget なので BURST 回分まで続けて通る。 */
public enum RequestLimit {
    /** 落とすと統計画面が空欄のままになるので、これより厳しくしない。 */
    STATS(20),
    VILLAGER(20),
    /** 命中時は間隔を無視してすぐに問い合わせるので、これより厳しくすると通常の問い合わせを捨てる。 */
    QUERY(1);

    public final int interval;

    RequestLimit(int interval) {
        this.interval = interval;
    }
}
