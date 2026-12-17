use std::collections::{BTreeMap, BTreeSet};

use petgraph::{
    graph::{NodeIndex, UnGraph},
    visit::{Bfs, EdgeRef},
};

use crate::{
    domain::{Activity, Dataset, Endpoint, EntityType, Relationship},
    dto::{GraphEdge, GraphNode, GraphSnapshot, NodeDetail, Position},
    error::{Error, Result},
};

pub(super) struct VisibleGraph<'a> {
    network: UnGraph<Endpoint, &'a Relationship>,
    indices: BTreeMap<Endpoint, NodeIndex>,
    dataset: &'a Dataset,
}

impl<'a> VisibleGraph<'a> {
    pub(super) fn new(dataset: &'a Dataset, activities: &[&Activity]) -> Self {
        let mut endpoints = BTreeSet::new();
        for activity in activities {
            let asset = dataset
                .asset(&activity.asset_id)
                .expect("validated asset reference");
            endpoints.insert(Endpoint {
                kind: EntityType::Asset,
                id: asset.id.clone(),
            });
            endpoints.insert(Endpoint {
                kind: EntityType::Facility,
                id: asset.facility_id.clone(),
            });
        }
        let mut network = UnGraph::default();
        let indices: BTreeMap<_, _> = endpoints
            .into_iter()
            .map(|endpoint| {
                let index = network.add_node(endpoint.clone());
                (endpoint, index)
            })
            .collect();
        for edge in &dataset.records().relationships {
            if let (Some(&source), Some(&target)) =
                (indices.get(&edge.source), indices.get(&edge.target))
            {
                network.add_edge(source, target, edge);
            }
        }
        Self {
            network,
            indices,
            dataset,
        }
    }

    fn node(&self, index: NodeIndex) -> GraphNode {
        let entity = &self.network[index];
        let (label, ordinal) = self
            .dataset
            .entity(entity)
            .expect("validated graph endpoint");
        let degree = self.network.neighbors(index).count();
        let degree_centrality = if self.network.node_count() > 1 {
            degree as f64 / (self.network.node_count() - 1) as f64
        } else {
            0.0
        };
        let total_entities =
            self.dataset.records().assets.len() + self.dataset.records().facilities.len();
        // Position depends on the active dataset, so surviving nodes keep their seed across filters.
        let angle = (ordinal as f64 / total_entities as f64) * std::f64::consts::TAU;
        GraphNode {
            id: entity.node_id(),
            entity: entity.clone(),
            label: label.to_owned(),
            degree,
            degree_centrality,
            position: Position {
                x: angle.cos(),
                y: angle.sin(),
            },
        }
    }

    pub(super) fn snapshot(&self) -> GraphSnapshot {
        let nodes = self
            .network
            .node_indices()
            .map(|index| self.node(index))
            .collect();
        let mut edges: Vec<_> = self
            .network
            .edge_references()
            .map(|reference| {
                let edge = reference.weight();
                let endpoints = [
                    &self.network[reference.source()],
                    &self.network[reference.target()],
                ];
                let (source, target) = if endpoints[0] <= endpoints[1] {
                    (endpoints[0], endpoints[1])
                } else {
                    (endpoints[1], endpoints[0])
                };
                GraphEdge {
                    id: edge.id.clone(),
                    source: source.node_id(),
                    target: target.node_id(),
                    kind: edge.kind,
                    weight: edge.weight,
                }
            })
            .collect();
        edges.sort_unstable_by(|left, right| left.id.cmp(&right.id));
        GraphSnapshot { nodes, edges }
    }

    pub(super) fn detail(&self, endpoint: &Endpoint) -> Result<NodeDetail> {
        let &index = self.indices.get(endpoint).ok_or(Error::NotFound)?;
        let mut neighbors: Vec<_> = self
            .network
            .neighbors(index)
            .map(|neighbor| self.node(neighbor))
            .collect();
        neighbors.sort_unstable_by(|left, right| left.id.cmp(&right.id));
        let mut traversal = Bfs::new(&self.network, index);
        let mut component_size = 0;
        while traversal.next(&self.network).is_some() {
            component_size += 1;
        }
        Ok(NodeDetail {
            node: self.node(index),
            neighbors,
            component_size,
        })
    }
}
