import Foundation
import AppKit

// Invoke from rotary-step-lab. Compare each saved frame with one expected highlighted tile.
let colors = [(123,120),(320,110),(537,116),(119,192),(485,195),(118,270),(328,270),(536,270)]
let tiles = Array("ABCDEFGH")
let frames = ["pan","c","d","c2","e","h","e2","c3","a","first"]
    + (1...8).map { "r\($0)" } + (1...8).map { "l\($0)" }
let expected = Array("ACDCEHECAA" + "BCDEFGHH" + "GFEDCBAA")
let steps = try String(contentsOfFile:"results/steps.log",encoding:.utf8)
    .components(separatedBy:"\n").filter { $0.contains("step=") }
let order = Array("BC DCEHECBA A BCDEFGHH GFEDCBAA".filter { $0 != " " })
let inputs = Array("RRRLDDUULLL" + "RRRRRRRR" + "LLLLLLLL")
let commands: [Character:String] = ["R":"NEXT", "L":"PREV", "D":"DOWN", "U":"UP"]
precondition(steps.count == 27 && frames.count == expected.count)
for i in steps.indices {
    let before: Character = i == 0 ? "A" : order[i-1]
    let match = "step=\(i+1) \(commands[inputs[i]]!) \(before)->\(order[i]) pan=true selected=\(order[i])"
    precondition(steps[i].contains(match), steps[i])
}
for (file,want) in zip(frames,expected) {
    let data = try Data(contentsOf: URL(fileURLWithPath:"results/\(file).png"))
    let img = NSBitmapImageRep(data:data)!
    var selected = ""
    for (i,point) in colors.enumerated() {
        let c = img.colorAt(x:point.0,y:point.1)!.usingColorSpace(.sRGB)!
        if c.greenComponent > 0.68 && c.blueComponent > 0.7 && c.redComponent < 0.54 {
            selected.append(tiles[i])
        }
    }
    print(file,selected,selected == String(want) ? "PASS" : "FAIL expected \(want)")
    if selected != String(want) {exit(1)}
}
print("PASS 27 events, 26 frames (including entry)")
