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

public final class HakureiCustomerDefinitions {
    private HakureiCustomerDefinitions() {}

    public static void reimu(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.REIMU,
                new CustomerBudget(150, 300),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.FILLING,
                        FoodProperties.SWEET,
                        FoodProperties.ECONOMICAL
                ),
                List.of(
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.EXPENSIVE
                ),
                List.of(
                        BeverageProperties.ALCOHOL_FREE,
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.CAN_HEATED
                ),
                List.of(
                        RoleChatConsts.ROLE_REIMU_CHAT_0,
                        RoleChatConsts.ROLE_REIMU_CHAT_1,
                        RoleChatConsts.ROLE_REIMU_CHAT_2,
                        RoleChatConsts.ROLE_REIMU_CHAT_3,
                        RoleChatConsts.ROLE_REIMU_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_REIMU_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIMU_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIMU_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIMU_3
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_REIMU_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_REIMU_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_REIMU_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_REIMU_EVALUATION_SEENREPELL
                )
        );
    }

    public static void suika(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.SUIKA,
                new CustomerBudget(600, 800),
                List.of(
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.PETITE
                ),
                List.of(
                        FoodProperties.GREASY
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.DIRECT_DRINKING
                ),
                List.of(
                        RoleChatConsts.ROLE_SUIKA_CHAT_0,
                        RoleChatConsts.ROLE_SUIKA_CHAT_1,
                        RoleChatConsts.ROLE_SUIKA_CHAT_2,
                        RoleChatConsts.ROLE_SUIKA_CHAT_3,
                        RoleChatConsts.ROLE_SUIKA_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_SUIKA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUIKA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUIKA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUIKA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_SUIKA_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_SUIKA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_SUIKA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_SUIKA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_SUIKA_EVALUATION_SEENREPELL
                )
        );
    }

    public static void tenshi(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.TENSHI,
                new CustomerBudget(2000, 3000),
                List.of(
                        FoodProperties.LEGENDARY,
                        FoodProperties.LIGHT,
                        FoodProperties.SWEET,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.FRUITY,
                        FoodProperties.EXPENSIVE
                ),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.GREASY
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.COCKTAIL
                ),
                List.of(
                        RoleChatConsts.ROLE_TENSHI_CHAT_0,
                        RoleChatConsts.ROLE_TENSHI_CHAT_1,
                        RoleChatConsts.ROLE_TENSHI_CHAT_2,
                        RoleChatConsts.ROLE_TENSHI_CHAT_3,
                        RoleChatConsts.ROLE_TENSHI_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_TENSHI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_TENSHI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_TENSHI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_TENSHI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_TENSHI_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_TENSHI_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_TENSHI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_TENSHI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_TENSHI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_TENSHI_EVALUATION_SEENREPELL
                )
        );
    }
}
