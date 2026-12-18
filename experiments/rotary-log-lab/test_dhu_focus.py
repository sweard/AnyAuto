import unittest
from unittest.mock import patch

import dhu_focus as f


LOST = """mCallState=0
mCallState=0
mInputShown=false
activeProjectionApps: {CarRegionId{regionId=0 carDisplayId=CarDisplayId{displayId=0}}=ProjectionApp(appKey=AppKey(componentName=ComponentInfo{com.zole.anyauto.debug/com.mag.anyauto.car.AnyAutoService}, profileType=PERSONAL))}
Window GhFacetBar
hasFocus = false
activity state:RESUMED
isShowing:true
attachedToWindow:true
hasInputFocus:false
windowHasFocus:false
template_view (TemplateView) [shown, focusable]"""
READY = LOST.replace("Focus:false", "Focus:true").replace("focusable]", "focusable, hasFocus, hasWindowFocus]")


class FocusTest(unittest.TestCase):
    def test_live_template(self):
        self.assertEqual(f.state(READY), "ready")
        self.assertEqual(f.state(LOST), "lost")

    def test_blocked(self):
        for sample in [
            "", LOST.replace(f.DEBUG, "com.zole.anyauto/.Service"),
            LOST.replace("regionId=0", "regionId=1"),
            LOST.replace("mCallState=0", "mCallState=2", 1),
            LOST.replace("mInputShown=false", "mInputShown=true"),
            LOST.replace("hasFocus = false", "hasFocus = true"),
            LOST.replace("RESUMED", "PAUSED"),
            LOST.replace("windowHasFocus:false", "windowHasFocus:true"),
            LOST + "\nWindow IncomingCall", LOST + "\nvoice_plate (FrameLayout) [shown]",
            LOST + "\nCriticalUi -- isSecureAndNotReadable: true",
            READY + "\nlauncher [focused, hasWindowFocus]\nhasFocus = true",
        ]:
            with self.subTest(sample=sample):
                self.assertNotIn(f.state(sample), ("ready", "lost"))

    @patch("dhu_focus.time.sleep")
    def test_request_once_then_check(self, _):
        for states, allowed, expected in [
            (["ready"], True, []), (["busy"], False, []),
            (["lost", "lost", "ready"], True, ["focus video on"]),
            (["lost", "rail or overlay"], False, ["focus video on"]),
            (["lost"]*4, False, ["focus video on"]),
        ]:
            actions = []
            self.assertEqual(f.ensure_focus(iter(states).__next__, actions.append), allowed)
            self.assertEqual(actions, expected)


if __name__ == "__main__":
    unittest.main()
