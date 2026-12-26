import Foundation

/// 极简 XML -> 结构（忽略属性，重复标签自动变数组）。对照 Xml.java。
enum Xml {

    struct ParseError: Error { let msg: String }

    final class Box {
        var pairs: [(String, JVal)] = []
    }

    static func parse(_ s: String) throws -> JVal {
        let root = Box()
        var stack: [String] = []
        var containers: [Box] = [root]
        var text = ""
        let chars = Array(s)
        var i = 0

        func put(_ box: Box, _ name: String, _ node: JVal) {
            if let idx = box.pairs.firstIndex(where: { $0.0 == name }) {
                let old = box.pairs[idx].1
                if case .arr(let a) = old {
                    var list = a
                    list.append(node)
                    box.pairs[idx].1 = .arr(list)
                } else {
                    box.pairs[idx].1 = .arr([old, node])
                }
            } else {
                box.pairs.append((name, node))
            }
        }

        func flush() {
            let t = text.trimmingCharacters(in: .whitespacesAndNewlines)
            text = ""
            if t.isEmpty { return }
            let cur = containers[containers.count - 1]
            if cur.pairs.isEmpty { cur.pairs.append(("text", .str(t))) }
        }

        while i < chars.count {
            let c = chars[i]
            if c == "<" {
                flush()
                guard let end = chars[i...].firstIndex(of: ">") else { break }
                let tag = String(chars[(i + 1)..<end]).trimmingCharacters(in: .whitespacesAndNewlines)
                i = end + 1
                if tag.hasPrefix("?") || tag.hasPrefix("!") { continue }
                if tag.hasPrefix("/") {
                    if !stack.isEmpty {
                        let name = stack.removeLast()
                        if containers.count > 1 {
                            let child = containers.removeLast()
                            put(containers[containers.count - 1], name, .obj(child.pairs))
                        }
                    }
                    continue
                }
                var t = tag
                let selfClose = t.hasSuffix("/")
                if selfClose { t = String(t.dropLast()).trimmingCharacters(in: .whitespaces) }
                let name: String
                if let sp = t.firstIndex(of: " ") { name = String(t[t.startIndex..<sp]) } else { name = t }
                if selfClose {
                    put(containers[containers.count - 1], name, .obj([]))
                } else {
                    stack.append(name)
                    containers.append(Box())
                }
                continue
            }
            text.append(c)
            i += 1
        }
        flush()

        // 收尾：没闭合的节点按已收集内容回填
        while containers.count > 1 {
            let child = containers.removeLast()
            put(containers[containers.count - 1], stack.isEmpty ? "node" : stack.removeLast(), .obj(child.pairs))
        }

        if root.pairs.count == 1 { return root.pairs[0].1 }
        if root.pairs.isEmpty { return .str(text.trimmingCharacters(in: .whitespacesAndNewlines)) }
        return .obj(root.pairs)
    }
}
