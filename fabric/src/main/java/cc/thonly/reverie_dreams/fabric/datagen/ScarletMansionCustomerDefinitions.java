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

public final class ScarletMansionCustomerDefinitions {
    private ScarletMansionCustomerDefinitions() {}

    public static void remilia(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.REMILIA,
                new CustomerBudget(4950, 5000),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.LEGENDARY,
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.SWEET,
                        FoodProperties.RAW
                ),
                List.of(
                        FoodProperties.SALTY,
                        FoodProperties.SPICY,
                        FoodProperties.SOUR,
                        FoodProperties.ECONOMICAL
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.WESTERN_WINE,
                        BeverageProperties.SWEET,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_REMILIA_CHAT_0,
                        RoleChatConsts.ROLE_REMILIA_CHAT_1,
                        RoleChatConsts.ROLE_REMILIA_CHAT_2,
                        RoleChatConsts.ROLE_REMILIA_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_REMILIA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_REMILIA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_REMILIA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_REMILIA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_REMILIA_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_REMILIA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_REMILIA_DESCRIPTION_1
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_REMILIA_EVALUATION_SEENREPELL
                )
        );
    }

    public static void flandre(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.FLANDRE,
                new CustomerBudget(2500, 3200),
                List.of(
                        FoodProperties.RAW,
                        FoodProperties.SIGNATURE,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.FIERY,
                        FoodProperties.BIZARRE,
                        FoodProperties.SPICY
                ),
                List.of(),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.PUNGENT
                ),
                List.of(
                        RoleChatConsts.ROLE_FLANDRE_CHAT_0,
                        RoleChatConsts.ROLE_FLANDRE_CHAT_1,
                        RoleChatConsts.ROLE_FLANDRE_CHAT_2,
                        RoleChatConsts.ROLE_FLANDRE_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_5,
                        CustomerOrderConsts.CUSTOMER_ORDER_FLANDRE_6
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_FLANDRE_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_FLANDRE_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_FLANDRE_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_FLANDRE_EVALUATION_SEENREPELL
                )
        );
    }

    public static void meirin(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.MEIRIN,
                new CustomerBudget(200, 400),
                List.of(
                        FoodProperties.FILLING,
                        FoodProperties.POWER_SURGE
                ),
                List.of(
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.BIZARRE,
                        FoodProperties.FRUITY
                ),
                List.of(
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.CLASSICAL,
                        BeverageProperties.REFRESHING
                ),
                List.of(
                        RoleChatConsts.ROLE_MEIRIN_CHAT_0,
                        RoleChatConsts.ROLE_MEIRIN_CHAT_1,
                        RoleChatConsts.ROLE_MEIRIN_CHAT_2,
                        RoleChatConsts.ROLE_MEIRIN_CHAT_3,
                        RoleChatConsts.ROLE_MEIRIN_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_MEIRIN_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_MEIRIN_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_MEIRIN_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_MEIRIN_3
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_MEIRIN_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_MEIRIN_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_MEIRIN_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_MEIRIN_EVALUATION_SEENREPELL
                )
        );
    }

    public static void patchouli(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.PATCHOULI,
                new CustomerBudget(600, 1000),
                List.of(
                        FoodProperties.GOURMET,
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.SWEET,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.DREAMLIKE
                ),
                List.of(
                        FoodProperties.SALTY,
                        FoodProperties.RAW,
                        FoodProperties.FIERY,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.COCKTAIL,
                        BeverageProperties.LIQUEUR,
                        BeverageProperties.BUBBLE
                ),
                List.of(
                        RoleChatConsts.ROLE_PATCHOULI_CHAT_0,
                        RoleChatConsts.ROLE_PATCHOULI_CHAT_1,
                        RoleChatConsts.ROLE_PATCHOULI_CHAT_2,
                        RoleChatConsts.ROLE_PATCHOULI_CHAT_3,
                        RoleChatConsts.ROLE_PATCHOULI_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_PATCHOULI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_PATCHOULI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_PATCHOULI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_PATCHOULI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_PATCHOULI_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_PATCHOULI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_PATCHOULI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_PATCHOULI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_PATCHOULI_EVALUATION_SEENREPELL
                )
        );
    }
}
