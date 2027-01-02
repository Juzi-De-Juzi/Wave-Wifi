import SwiftUI

/// 按可用宽度自动换行的布局：每个子视图保持自己的宽度，放不下就另起一行。
/// 用于工具页的动作按钮组（Base64 / URL / HTML 这种一屏放不下的情况）。
struct FlowLayout: Layout {
    var spacing: CGFloat = 10
    var rowSpacing: CGFloat = 10

    func sizeThatFits(proposal: ProposedViewSize,
                      subviews: Subviews,
                      cache: inout Void) -> CGSize {
        let width = proposal.width ?? 0
        let rows = rows(for: width, subviews: subviews)
        var height: CGFloat = 0
        for (i, row) in rows.enumerated() {
            if i > 0 { height += rowSpacing }
            height += row.map { $0.sizeThatFits(.unspecified).height }.max() ?? 0
        }
        return CGSize(width: width, height: height)
    }

    func placeSubviews(in bounds: CGRect,
                       proposal: ProposedViewSize,
                       subviews: Subviews,
                       cache: inout Void) {
        let rows = rows(for: bounds.width, subviews: subviews)
        var y = bounds.minY
        for (i, row) in rows.enumerated() {
            if i > 0 { y += rowSpacing }
            var x = bounds.minX
            var rowHeight: CGFloat = 0
            for view in row {
                let size = view.sizeThatFits(.unspecified)
                view.place(at: CGPoint(x: x, y: y), anchor: .topLeading,
                           proposal: ProposedViewSize(size))
                x += size.width + spacing
                rowHeight = max(rowHeight, size.height)
            }
            y += rowHeight
        }
    }

    private func rows(for width: CGFloat, subviews: Subviews) -> [[LayoutSubview]] {
        var result: [[LayoutSubview]] = [[]]
        var x: CGFloat = 0
        for view in subviews {
            let w = view.sizeThatFits(.unspecified).width
            let limit = width > 0 ? width : .greatestFiniteMagnitude
            if let current = result.last, !current.isEmpty, x + spacing + w > limit {
                result.append([view])
                x = w
            } else {
                if !(result.last?.isEmpty ?? true) { x += spacing }
                result[result.count - 1].append(view)
                x += w
            }
        }
        return result
    }
}
