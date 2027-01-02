package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.CustomerBudget;
import cc.thonly.reverie_dreams.data.CustomerEvaluation;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.registry.content.CustomerEvaluationConsts;
import cc.thonly.reverie_dreams.registry.content.CustomerOrderConsts;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.RoleChatConsts;
import cc.thonly.reverie_dreams.registry.content.RoleDescriptionConsts;
import java.util.List;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomerProvider;

public final class IndependentCustomerDefinitions {
    private IndependentCustomerDefinitions() {}

    public static void kazami_yuka(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.KAZAMI_YUKA,
                new CustomerBudget(1200, 1800),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.LEGENDARY,
                        FoodProperties.LIGHT,
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.DREAMLIKE,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.FILLING,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SALTY,
                        FoodProperties.FIERY
                ),
                List.of(
                        BeverageProperties.COCKTAIL,
                        BeverageProperties.WESTERN_WINE,
                        BeverageProperties.LIQUEUR,
                        BeverageProperties.MODERN
                ),
                List.of(
                        RoleChatConsts.ROLE_KAZAMI_YUKA_CHAT_0,
                        RoleChatConsts.ROLE_KAZAMI_YUKA_CHAT_1,
                        RoleChatConsts.ROLE_KAZAMI_YUKA_CHAT_2,
                        RoleChatConsts.ROLE_KAZAMI_YUKA_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAZAMI_YUKA_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KAZAMI_YUKA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KAZAMI_YUKA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KAZAMI_YUKA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KAZAMI_YUKA_EVALUATION_LACKMONEYNORMAL,
                        null,
                        null
                )
        );
    }

    public static void kijin_seijia(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.KIJIN_SEIJIA,
                new CustomerBudget(300, 600),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.FIERY,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.BIZARRE,
                        FoodProperties.FLAMING
                ),
                List.of(
                        FoodProperties.GOURMET
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.SOJU,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.PUNGENT
                ),
                List.of(
                        RoleChatConsts.ROLE_KIJIN_SEIJIA_CHAT_0,
                        RoleChatConsts.ROLE_KIJIN_SEIJIA_CHAT_1,
                        RoleChatConsts.ROLE_KIJIN_SEIJIA_CHAT_2,
                        RoleChatConsts.ROLE_KIJIN_SEIJIA_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_KIJIN_SEIJIA_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KIJIN_SEIJIA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KIJIN_SEIJIA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KIJIN_SEIJIA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KIJIN_SEIJIA_EVALUATION_SEENREPELL
                )
        );
    }

    public static void sukuna_shinmyoumaru(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.SUKUNA_SHINMYOUMARU,
                new CustomerBudget(600, 1200),
                List.of(
                        FoodProperties.LEGENDARY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SWEET,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.CULTURAL_DEPTH,
                        FoodProperties.PETITE,
                        FoodProperties.FLAMING
                ),
                List.of(
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.BUBBLE,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_SUKUNA_SHINMYOUMARU_CHAT_0,
                        RoleChatConsts.ROLE_SUKUNA_SHINMYOUMARU_CHAT_1,
                        RoleChatConsts.ROLE_SUKUNA_SHINMYOUMARU_CHAT_2,
                        RoleChatConsts.ROLE_SUKUNA_SHINMYOUMARU_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUKUNA_SHINMYOUMARU_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_SUKUNA_SHINMYOUMARU_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_SUKUNA_SHINMYOUMARU_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_SUKUNA_SHINMYOUMARU_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_SUKUNA_SHINMYOUMARU_EVALUATION_SEENREPELL
                )
        );
    }

    public static void imaizumi_kagerou(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.IMAIZUMI_KAGEROU,
                new CustomerBudget(300, 600),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.COOL
                ),
                List.of(
                        FoodProperties.FIERY
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.SAKE,
                        BeverageProperties.DIRECT_DRINKING
                ),
                List.of(
                        RoleChatConsts.ROLE_IMAIZUMI_KAGEROU_CHAT_0,
                        RoleChatConsts.ROLE_IMAIZUMI_KAGEROU_CHAT_1,
                        RoleChatConsts.ROLE_IMAIZUMI_KAGEROU_CHAT_2,
                        RoleChatConsts.ROLE_IMAIZUMI_KAGEROU_CHAT_3,
                        RoleChatConsts.ROLE_IMAIZUMI_KAGEROU_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_IMAIZUMI_KAGEROU_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_IMAIZUMI_KAGEROU_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_IMAIZUMI_KAGEROU_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_IMAIZUMI_KAGEROU_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_IMAIZUMI_KAGEROU_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_IMAIZUMI_KAGEROU_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_IMAIZUMI_KAGEROU_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_IMAIZUMI_KAGEROU_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_IMAIZUMI_KAGEROU_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_IMAIZUMI_KAGEROU_EVALUATION_SEENREPELL
                )
        );
    }

    public static void hutatsuiwa_mamizou(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.HUTATSUIWA_MAMIZOU,
                new CustomerBudget(1000, 1200),
                List.of(
                        FoodProperties.AQUATIC_PRODUCTS,
                        FoodProperties.HOMESTYLE,
                        FoodProperties.LEGENDARY,
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.FRUITY
                ),
                List.of(
                        FoodProperties.FIERY,
                        FoodProperties.SPICY
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.SOJU,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_HUTATSUIWA_MAMIZOU_CHAT_0,
                        RoleChatConsts.ROLE_HUTATSUIWA_MAMIZOU_CHAT_1,
                        RoleChatConsts.ROLE_HUTATSUIWA_MAMIZOU_CHAT_2,
                        RoleChatConsts.ROLE_HUTATSUIWA_MAMIZOU_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_HUTATSUIWA_MAMIZOU_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_HUTATSUIWA_MAMIZOU_DESCRIPTION_0
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_HUTATSUIWA_MAMIZOU_EVALUATION_SEENREPELL
                )
        );
    }
}
