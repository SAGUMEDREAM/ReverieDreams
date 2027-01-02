package cc.thonly.reverie_dreams.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindCaveAmbienceTest {
    @Test void bothSeaLevelsKeepWindBelowTheSurfaceAndWithinTheFirstCave() {
        for(int sea:new int[]{1024,640}) {
            assertTrue(WindCaveAmbience.contains(sea,3424.5,sea+23,8604.5));
            assertFalse(WindCaveAmbience.contains(sea,3424.5,sea+120,8604.5));
            assertFalse(WindCaveAmbience.contains(sea,3424.5,sea+21,8604.5));
            assertFalse(WindCaveAmbience.contains(sea,3424.5,sea+31,8604.5));
            assertFalse(WindCaveAmbience.contains(sea,3450,sea+23,8604.5));
            assertFalse(WindCaveAmbience.contains(sea,3424.5,sea+44,8656.5));
            assertFalse(WindCaveAmbience.contains(sea,3424.5,sea-6,8535.9));
        }
        assertFalse(WindCaveAmbience.contains(640,3424.5,1047,8604.5),"old absolute Y must not match the lowered map");
    }
    @Test void descendingGradeUsesTheSameBlockColumnAcrossFractionalPositions() {
        for(int sea:new int[]{1024,640})for(int z=8536;z<8640;z++) {
            int floor=sea+(int)Math.floor(43+(8656-z)*(-51.0/128));
            for(double dz:new double[]{0,.49,.99}) {
                assertTrue(WindCaveAmbience.contains(sea,3424.5,floor+.5,z+dz));
                assertFalse(WindCaveAmbience.contains(sea,3424.5,floor-1,z+dz));
            }
        }
    }
}
