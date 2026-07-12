package com.subkeeper.app.data.model

import java.time.LocalDate

/**
 * サブスクリプションのドメインモデル。Room の Entity とは独立させ、
 * UI/ドメイン層が永続化の詳細に依存しないようにする。
 */
data class Subscription(
    val id: Long = 0,
    val serviceName: String,
    val price: Long,
    /** ユーザーが入力した契約開始日。更新日はこの日付と [frequency] から計算する。 */
    val contractStartDate: LocalDate,
    /**
     * 直近の更新日の計算結果（キャッシュ）。[contractStartDate] と [frequency] から
     * いつでも再計算できるため、真実のソースは常に契約開始日側にある。
     */
    val nextRenewalDate: LocalDate,
    val frequency: RenewalFrequency,
    /** [frequency] が [RenewalFrequency.CUSTOM] の場合のみ使用する間隔の数値（例: 14）。 */
    val customIntervalValue: Int? = null,
    /** [frequency] が [RenewalFrequency.CUSTOM] の場合のみ使用する間隔の単位（例: 日）。 */
    val customIntervalUnit: CustomIntervalUnit? = null,
    val memo: String = "",
    /** プリセットカタログから選択した場合の [com.subkeeper.app.catalog.PresetService.id]。手入力の場合は null。 */
    val serviceId: String? = null,
    /** 公式サイトなどのURL。プリセット選択時は自動入力、手入力サービスでも任意設定できる。 */
    val websiteUrl: String? = null,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val reminderOffsets: Set<ReminderOffset> = DEFAULT_REMINDER_OFFSETS,
)
