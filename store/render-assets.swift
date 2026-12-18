import AppKit

let root = URL(fileURLWithPath: FileManager.default.currentDirectoryPath)
let assets = root.appendingPathComponent("store/assets")
try FileManager.default.createDirectory(at: assets, withIntermediateDirectories: true)
func color(_ hex: UInt32) -> NSColor {
    NSColor(srgbRed: CGFloat((hex >> 16) & 255) / 255, green: CGFloat((hex >> 8) & 255) / 255, blue: CGFloat(hex & 255) / 255, alpha: 1)
}
let ink = color(0xF4F6EF), green = color(0xB6E88B), muted = color(0x9AA8A4)
func label(_ text: String, _ x: CGFloat, _ y: CGFloat, _ size: CGFloat, _ weight: NSFont.Weight = .regular, _ foreground: NSColor = ink, _ width: CGFloat = 950) {
    let style = NSMutableParagraphStyle()
    style.lineSpacing = 0
    NSAttributedString(string: text, attributes: [.font: NSFont.systemFont(ofSize: size, weight: weight), .foregroundColor: foreground, .paragraphStyle: style]).draw(in: NSRect(x:x,y:y,width:width,height:size*3))
}
func mark(_ ctx: CGContext, _ x: CGFloat, _ y: CGFloat, _ scale: CGFloat) {
    ctx.saveGState()
    ctx.translateBy(x:x,y:y)
    ctx.scaleBy(x:scale,y:scale)
    ctx.translateBy(x:54,y:54)
    ctx.rotate(by: -.pi * 25 / 180)
    ctx.translateBy(x:-54,y:-54)
    ctx.setFillColor(green.cgColor)
    ctx.addPath(CGPath(roundedRect: CGRect(x:26,y:18,width:22,height:56), cornerWidth:6, cornerHeight:6, transform:nil))
    ctx.addPath(CGPath(roundedRect: CGRect(x:60,y:34,width:22,height:56), cornerWidth:6, cornerHeight:6, transform:nil))
    ctx.fillPath()
    ctx.restoreGState()
}
func render(_ name: String, _ width: Int, _ height: Int, _ content: (CGContext) -> Void) throws {
    let cgContext = CGContext(data:nil,width:width,height:height,bitsPerComponent:8,bytesPerRow:width*4,space:CGColorSpaceCreateDeviceRGB(),bitmapInfo:CGImageAlphaInfo.noneSkipLast.rawValue)!
    let context = NSGraphicsContext(cgContext:cgContext,flipped:true)
    NSGraphicsContext.saveGraphicsState()
    context.cgContext.translateBy(x:0,y:CGFloat(height))
    context.cgContext.scaleBy(x:1,y:-1)
    NSGraphicsContext.current = NSGraphicsContext(cgContext:context.cgContext, flipped:true)
    context.cgContext.setFillColor(color(0x0A0F11).cgColor)
    context.cgContext.fill(CGRect(x:0,y:0,width:width,height:height))
    content(context.cgContext)
    NSGraphicsContext.restoreGraphicsState()
    try NSBitmapImageRep(cgImage:cgContext.makeImage()!).representation(using:.png,properties:[:])!.write(to:assets.appendingPathComponent(name))
}
try render("icon-512.png",512,512) { ctx in mark(ctx,0,0,512/108) }
try render("feature-graphic.png",1024,500) { ctx in
    let gradient = CGGradient(colorsSpace:CGColorSpaceCreateDeviceRGB(),colors:[color(0x18312B).cgColor,color(0x0A0F11).cgColor,color(0x172830).cgColor] as CFArray,locations:[0,0.6,1])!
    ctx.drawLinearGradient(gradient,start:CGPoint(x:1024,y:0),end:CGPoint(x:0,y:500),options:[])
    ctx.setStrokeColor(color(0x355345).cgColor)
    ctx.setLineWidth(1)
    for radius in [165,225,285] { ctx.strokeEllipse(in:CGRect(x:790-radius,y:260-radius,width:radius*2,height:radius*2)) }
    mark(ctx,640,105,2.7)
    label("Cloud Relay",60,48,25,.semibold)
    label("Your games.",57,145,67,.semibold)
    label("Your cloud.",57,220,67,.semibold,green)
    label("One place to start your next session.",61,325,20,.regular,muted)
    label("Boosteroid  ·  GeForce NOW  ·  Xbox Cloud Gaming",61,433,16,.medium,muted)
}
print("Exported 24-bit RGB icon and feature graphic.")
let source = root.appendingPathComponent("store/source")
func screenshot(_ name: String, _ rect: NSRect) {
    NSImage(contentsOf:source.appendingPathComponent(name))!.draw(in:rect,from:.zero,operation:.sourceOver,fraction:1,respectFlipped:true,hints:[.interpolation:NSImageInterpolation.high])
}
try render("01-choose-your-cloud.png",1080,1920) { ctx in
    label("CLOUD RELAY / 01",70,65,21,.medium,green)
    label("Your next session.\nOne tap away.",65,122,76,.semibold)
    label("Open your favourite cloud gaming service.",70,323,25,.regular,muted)
    screenshot("home-phone.png",NSRect(x:125,y:430,width:830,height:1520))
}
try render("02-your-services.png",1080,1920) { ctx in
    label("CLOUD RELAY / 02",70,65,21,.medium,green)
    label("Your services.\nTogether.",65,122,76,.semibold)
    label("Sign in directly with your provider account.",70,323,25,.regular,muted)
    screenshot("home-phone-services.png",NSRect(x:125,y:430,width:830,height:1520))
}
try render("03-session-resolution.png",1080,1920) { ctx in
    label("CLOUD RELAY / 03",70,65,21,.medium,green)
    label("Your screen.\nYour settings.",65,122,76,.semibold)
    label("Choose the target for your next Xbox stream.",70,323,25,.regular,muted)
    screenshot("xbox-resolution.png",NSRect(x:120,y:510,width:840,height:1033))
    label("Delivery depends on your provider, plan and device.",70,1660,24,.regular,muted)
}
try render("tablet-01-services.png",1920,1080) { ctx in
    label("CLOUD RELAY",80,55,24,.medium,green)
    label("More room to play.",76,100,72,.semibold)
    label("A native home for your cloud gaming services.",80,207,27,.regular,muted)
    screenshot("home-wide.png",NSRect(x:485,y:312,width:950,height:691))
}
