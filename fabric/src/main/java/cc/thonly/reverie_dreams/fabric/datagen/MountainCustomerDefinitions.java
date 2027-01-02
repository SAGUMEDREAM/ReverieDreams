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

public final class MountainCustomerDefinitions {
    private MountainCustomerDefinitions() {}

    public static void register(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.KAWASIRO_NITORI,
                new CustomerBudget(400, 500),
                List.of(
                        FoodProperties.AQUATIC_PRODUCTS,
                        FoodProperties.GOURMET,
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.SALTY,
                        FoodProperties.SIGNATURE,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.CULTURAL_DEPTH
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.SAKE,
                        BeverageProperties.DIRECT_DRINKING
                ),
                List.of(
                        RoleChatConsts.ROLE_KAWASIRO_NITORI_CHAT_0,
                        RoleChatConsts.ROLE_KAWASIRO_NITORI_CHAT_1,
                        RoleChatConsts.ROLE_KAWASIRO_NITORI_CHAT_2,
                        RoleChatConsts.ROLE_KAWASIRO_NITORI_CHAT_3,
                        RoleChatConsts.ROLE_KAWASIRO_NITORI_CHAT_4,
                        RoleChatConsts.ROLE_KAWASIRO_NITORI_CHAT_5
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KAWASIRO_NITORI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAWASIRO_NITORI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAWASIRO_NITORI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAWASIRO_NITORI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAWASIRO_NITORI_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAWASIRO_NITORI_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KAWASIRO_NITORI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KAWASIRO_NITORI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KAWASIRO_NITORI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KAWASIRO_NITORI_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.INUBASHIRI_MOMIZI,
                new CustomerBudget(300, 400),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        FoodProperties.LIGHT,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.DIRECT_DRINKING
                ),
                List.of(
                        RoleChatConsts.ROLE_INUBASHIRI_MOMIZI_CHAT_0,
                        RoleChatConsts.ROLE_INUBASHIRI_MOMIZI_CHAT_1,
                        RoleChatConsts.ROLE_INUBASHIRI_MOMIZI_CHAT_2,
                        RoleChatConsts.ROLE_INUBASHIRI_MOMIZI_CHAT_3,
                        RoleChatConsts.ROLE_INUBASHIRI_MOMIZI_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_INUBASHIRI_MOMIZI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_INUBASHIRI_MOMIZI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_INUBASHIRI_MOMIZI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_INUBASHIRI_MOMIZI_3
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_INUBASHIRI_MOMIZI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_INUBASHIRI_MOMIZI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_INUBASHIRI_MOMIZI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_INUBASHIRI_MOMIZI_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.KOCHIYA_SANAE,
                new CustomerBudget(400, 600),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SWEET,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.DREAMLIKE
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.RAW,
                        FoodProperties.FIERY,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.ALCOHOL_FREE,
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.SAKE,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.SWEET,
                        BeverageProperties.BITTER,
                        BeverageProperties.BUBBLE,
                        BeverageProperties.MODERN
                ),
                List.of(
                        RoleChatConsts.ROLE_KOCHIYA_SANAE_CHAT_0,
                        RoleChatConsts.ROLE_KOCHIYA_SANAE_CHAT_1,
                        RoleChatConsts.ROLE_KOCHIYA_SANAE_CHAT_2,
                        RoleChatConsts.ROLE_KOCHIYA_SANAE_CHAT_3,
                        RoleChatConsts.ROLE_KOCHIYA_SANAE_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KOCHIYA_SANAE_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOCHIYA_SANAE_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOCHIYA_SANAE_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOCHIYA_SANAE_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOCHIYA_SANAE_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KOCHIYA_SANAE_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KOCHIYA_SANAE_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KOCHIYA_SANAE_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KOCHIYA_SANAE_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.ALICE,
                new CustomerBudget(500, 800),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.GOURMET,
                        FoodProperties.WESTERN_STYLE,
                        FoodProperties.SWEET,
                        FoodProperties.CULTURAL_DEPTH
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.FILLING,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.WESTERN_WINE,
                        BeverageProperties.MODERN
                ),
                List.of(
                        RoleChatConsts.ROLE_ALICE_CHAT_0,
                        RoleChatConsts.ROLE_ALICE_CHAT_1,
                        RoleChatConsts.ROLE_ALICE_CHAT_2,
                        RoleChatConsts.ROLE_ALICE_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_ALICE_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_ALICE_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_ALICE_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_ALICE_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_ALICE_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_ALICE_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_ALICE_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_ALICE_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_ALICE_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.YATADERA_NARUMI,
                new CustomerBudget(300, 600),
                List.of(
                        FoodProperties.LIGHT,
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.CULTURAL_DEPTH,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.FILLING
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_YATADERA_NARUMI_CHAT_0,
                        RoleChatConsts.ROLE_YATADERA_NARUMI_CHAT_1,
                        RoleChatConsts.ROLE_YATADERA_NARUMI_CHAT_2,
                        RoleChatConsts.ROLE_YATADERA_NARUMI_CHAT_3,
                        RoleChatConsts.ROLE_YATADERA_NARUMI_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_YATADERA_NARUMI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_YATADERA_NARUMI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_YATADERA_NARUMI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_YATADERA_NARUMI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_YATADERA_NARUMI_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_YATADERA_NARUMI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_YATADERA_NARUMI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_YATADERA_NARUMI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_YATADERA_NARUMI_EVALUATION_SEENREPELL
                )
        );

    }


    public static void aya(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.AYA,
                new CustomerBudget(500, 600),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SIGNATURE,
                        FoodProperties.PHOTOGENIC
                ),
                List.of(
                        FoodProperties.WESTERN_STYLE
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE,
                        BeverageProperties.SOJU,
                        BeverageProperties.REFRESHING
                ),
                List.of(
                        RoleChatConsts.ROLE_AYA_CHAT_0,
                        RoleChatConsts.ROLE_AYA_CHAT_1,
                        RoleChatConsts.ROLE_AYA_CHAT_2,
                        RoleChatConsts.ROLE_AYA_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_AYA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_AYA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_AYA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_AYA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_AYA_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_AYA_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_AYA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_AYA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_AYA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_AYA_EVALUATION_SEENREPELL
                )
        );
    }

    public static void marisa(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.MARISA,
                new CustomerBudget(3000, 5000),
                List.of(
                        FoodProperties.LEGENDARY,
                        FoodProperties.GREASY,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.FIERY,
                        FoodProperties.MUSHROOMS
                ),
                List.of(
                        FoodProperties.BIZARRE
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.CAN_ADD_ICE
                ),
                List.of(
                        RoleChatConsts.ROLE_MARISA_CHAT_0,
                        RoleChatConsts.ROLE_MARISA_CHAT_1,
                        RoleChatConsts.ROLE_MARISA_CHAT_2,
                        RoleChatConsts.ROLE_MARISA_CHAT_3,
                        RoleChatConsts.ROLE_MARISA_CHAT_4
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_MARISA_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_MARISA_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_MARISA_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_MARISA_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_MARISA_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_MARISA_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_MARISA_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_MARISA_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_MARISA_EVALUATION_SEENREPELL
                )
        );
    }
}
